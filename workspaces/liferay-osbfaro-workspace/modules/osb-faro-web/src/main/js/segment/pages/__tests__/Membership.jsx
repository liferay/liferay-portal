import * as data from 'test/data';
import Membership, {MembershipChart} from '../Membership';
import React from 'react';
import {render, screen} from 'test/render';
import {Segment} from 'shared/util/records';
import {SegmentTypes} from 'shared/util/constants';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const defaultProps = {
	channelId: '123',
	groupId: '23',
	growthHistory: {data: []},
	id: '321',
	segment: data.getImmutableMock(Segment, data.mockSegment),
	segmentType: SegmentTypes.Batch,
	timeZoneId: 'UTC'
};

describe('Membership', () => {
	const WrappedComponent = props => (
		<WorkspacePage>
			<Membership {...defaultProps} {...props} />
		</WorkspacePage>
	);

	it('should render', async () => {
		const {container} = render(<WrappedComponent />);

		jest.runAllTimers();

		await waitForLoadingToBeRemoved(container);

		expect(
			screen.getByText(/^segment membership trend$/i)
		).toBeInTheDocument();
	});

	it('should not show processing when there is no membership update date', async () => {
		const {container} = render(
			<WrappedComponent
				segment={data.getImmutableMock(Segment, data.mockSegment, 0, {
					lastMembershipUpdateDate: null
				})}
			/>
		);

		jest.runAllTimers();

		await waitForLoadingToBeRemoved(container);

		expect(container).not.toHaveTextContent(/processing/i);
	});
});

describe('MembershipChart', () => {
	const WrappedComponent = props => (
		<WorkspacePage>
			<MembershipChart {...defaultProps} {...props} />
		</WorkspacePage>
	);

	it('should render', async () => {
		const {container} = render(<WrappedComponent />);

		jest.runAllTimers();

		await waitForLoadingToBeRemoved(container);

		expect(screen.getByText(/^members$/i)).toBeInTheDocument();
	});
});
