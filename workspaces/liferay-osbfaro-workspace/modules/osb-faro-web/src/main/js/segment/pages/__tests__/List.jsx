import * as API from 'shared/api';
import * as data from 'test/data';
import List from '../List';
import {mockStoreData, mockStoreDataLDP} from 'test/mock-store';
import React from 'react';
import {formatDateToTimeZone, getCustomDateTimeFormat} from 'shared/util/date';
import {getTimestamp} from 'test/data';
import {act, cleanup, fireEvent, render, screen, within} from 'test/render';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';
import {UnassignedSegmentsContext} from 'shared/context/unassignedSegments';
import {User} from 'shared/util/records';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const MOCK_UNASSIGNED_SEGMENTS_CONTEXT = {
	showUnassignedAlert: false,
	unassignedSegments: [],
	unassignedSegmentsDispatch: jest.fn()
};

const UnassignedSegmentsProvider = ({children}) => (
	<UnassignedSegmentsContext.Provider value={MOCK_UNASSIGNED_SEGMENTS_CONTEXT}>
		{children}
	</UnassignedSegmentsContext.Provider>
);

const renderList = ({ldpEnabled = true, storeData = mockStoreDataLDP} = {}) =>
	render(
		<WorkspacePage channelId='123' groupId='23' ldpEnabled={ldpEnabled}>
			<List
				channelId='123'
				currentUser={data.getImmutableMock(User, data.mockUser)}
				groupId='23'
			/>
		</WorkspacePage>,
		{
			storeData,
			wrapper: UnassignedSegmentsProvider
		}
	);

describe('List', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		jest.useFakeTimers();
	});

	afterEach(() => {
		cleanup();

		jest.useRealTimers();
	});

	it('should enable every segment option regardless of the segment count', async () => {
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(data.mockSearch(data.mockSegment, 20))
		);

		renderList();

		await act(async () => {
			jest.runAllTimers();
		});

		expect(
			screen.getByTestId('batch-segment-dropdown-item')
		).not.toHaveAttribute('disabled');
		expect(
			screen.getByTestId('real-time-segment-dropdown-item')
		).not.toHaveAttribute('disabled');

		expect(
			screen.getByText(/^new segment$/i).closest('button')
		).not.toBeDisabled();

		expect(API.projects.fetchFeatureUsages).not.toHaveBeenCalled();
	});

	it('should render', async () => {
		renderList();

		await waitForLoadingToBeRemoved(document.body);

		expect(screen.getByText(/^segments$/i)).toBeInTheDocument();
	});

	it('should show the sequential info icon for real time sequential segments', async () => {
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					segmentType: SegmentTypes.RealTime,
					sequential: true
				})
			)
		);

		const {container} = renderList();

		await waitForLoadingToBeRemoved(document.body);

		expect(container.querySelector('.sticker-info')).toBeInTheDocument();
	});

	it('should not show the sequential info icon for real time non-sequential segments', async () => {
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					segmentType: SegmentTypes.RealTime,
					sequential: false
				})
			)
		);

		const {container} = renderList();

		await waitForLoadingToBeRemoved(document.body);

		expect(
			container.querySelector('.sticker-info')
		).not.toBeInTheDocument();
	});

	it('should not show the sequential info icon for batch segments', async () => {
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					segmentType: SegmentTypes.Batch,
					sequential: true
				})
			)
		);

		const {container} = renderList();

		await waitForLoadingToBeRemoved(document.body);

		expect(
			container.querySelector('.sticker-info')
		).not.toBeInTheDocument();
	});

	it('shows the segment type dropdown', async () => {
		renderList();

		await act(async () => {
			jest.runAllTimers();
		});

		expect(
			screen.getByTestId('account-batch-segment-dropdown-item')
		).toBeInTheDocument();
		expect(
			screen.getByTestId('batch-segment-dropdown-item')
		).toBeInTheDocument();
		expect(
			screen.getByTestId('real-time-segment-dropdown-item')
		).toBeInTheDocument();

		const accountOption = screen.getByTestId(
			'account-batch-segment-dropdown-item'
		);

		const [accountGroup, individualGroup] = accountOption
			.closest('.dropdown-menu')
			.querySelectorAll('.dropdown-subheader');

		expect(accountGroup).toHaveTextContent(/account/i);
		expect(individualGroup).toHaveTextContent(/individual/i);
	});

	it('links straight to an individual batch segment for non-LDP plans', async () => {
		renderList({ldpEnabled: false, storeData: mockStoreData});

		await act(async () => {
			jest.runAllTimers();
		});

		expect(
			screen.queryByTestId('account-batch-segment-dropdown-item')
		).not.toBeInTheDocument();
		expect(
			screen.queryByTestId('batch-segment-dropdown-item')
		).not.toBeInTheDocument();
		expect(
			screen.queryByTestId('real-time-segment-dropdown-item')
		).not.toBeInTheDocument();

		const newSegmentLink = screen.getByTestId('new-segment-link');

		expect(newSegmentLink).toHaveTextContent(/new segment/i);
		expect(newSegmentLink).toHaveAttribute(
			'href',
			'/edit-segment?type=BATCH'
		);
	});

	it('shows the account count for account segments', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 1800,
					individualCount: 2300,
					lastMembershipUpdateDate: getTimestamp(),
					segmentCategory: SegmentCategories.Account
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getByText(/^account$/i)).toBeInTheDocument();
		expect(within(row).getByText('1.8K accounts')).toBeInTheDocument();
	});

	it('shows the individual count for individual segments', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 1800,
					individualCount: 2300,
					lastMembershipUpdateDate: getTimestamp(),
					segmentCategory: SegmentCategories.Individual
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getByText(/^individual$/i)).toBeInTheDocument();
		expect(within(row).getByText('2.3K individuals')).toBeInTheDocument();
	});

	it('shows zero as the membership of a segment without members', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 0,
					individualCount: 0,
					lastMembershipUpdateDate: getTimestamp(),
					segmentCategory: SegmentCategories.Individual
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getByText('0 individuals')).toBeInTheDocument();
	});

	it('shows zero as the membership of an account segment without accounts', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 0,
					individualCount: 2300,
					lastMembershipUpdateDate: getTimestamp(),
					segmentCategory: SegmentCategories.Account
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getByText('0 accounts')).toBeInTheDocument();
	});

	it('shows both columns as processing when the segment has never been counted', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 0,
					individualCount: 0,
					lastMembershipUpdateDate: null,
					segmentCategory: SegmentCategories.Individual
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getAllByText(/^processing$/i)).toHaveLength(2);
		expect(within(row).queryByText('0 individuals')).toBeNull();
	});

	it('hides a stale count behind processing when the segment has never been counted', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					accountsCount: 1800,
					individualCount: 2300,
					lastMembershipUpdateDate: null,
					segmentCategory: SegmentCategories.Individual
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getAllByText(/^processing$/i)).toHaveLength(2);
		expect(within(row).queryByText('2.3K individuals')).toBeNull();
	});

	it('shows the last membership update date', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					lastMembershipUpdateDate: getTimestamp()
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(
			within(row).getByText(
				formatDateToTimeZone(getTimestamp(), getCustomDateTimeFormat())
			)
		).toBeInTheDocument();
	});

	it('renders the last membership update date with the custom date time format', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					lastMembershipUpdateDate: Date.UTC(2026, 5, 10, 14, 30)
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(
			within(row).getByText('Jun 10, 2026, 2:30 PM')
		).toBeInTheDocument();
	});

	it('renders the modified date with the custom date format', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					dateModified: Date.UTC(2026, 5, 9, 23, 45)
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getByText('Jun 9, 2026')).toBeInTheDocument();
	});

	it('shows the last membership update date as processing while it is not available', async () => {
		API.projects.fetchFeatureUsages.mockResolvedValueOnce([]);
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(
				data.mockSearch(data.mockSegment, 1, {
					lastMembershipUpdateDate: null
				})
			)
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		expect(within(row).getAllByText(/^processing$/i)).toHaveLength(2);
	});

	it('opens the manage notifications modal from the row actions', async () => {
		API.individualSegment.search.mockReturnValue(
			Promise.resolve(data.mockSearch(data.mockSegment, 1))
		);

		renderList();

		await waitForLoadingToBeRemoved(document.body);

		const row = screen.getByText('Seattle0').closest('tr');

		fireEvent.click(within(row).getByRole('button', {name: /^menu$/i}));

		fireEvent.click(
			screen.getByRole('menuitem', {name: /^manage notifications$/i})
		);

		expect(
			await screen.findByText(/^manage segment notifications$/i)
		).toBeInTheDocument();
	});
});
