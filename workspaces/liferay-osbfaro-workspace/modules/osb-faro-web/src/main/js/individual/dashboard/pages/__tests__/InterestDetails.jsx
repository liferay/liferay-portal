import InterestDetails from '../InterestDetails';
import React from 'react';
import {cleanup, render} from 'test/render';
import {
	mockPreferenceReq,
	mockTimeRangeReq,
	mockTouchpointsReq
} from 'test/graphql-data';
import {waitForLoading} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const mockItems = [
	{
		__typename: 'PageMetric',
		assetId: 'https://www.liferay.com',
		assetTitle: 'Dashboard - Retail',
		avgTimeOnPageMetric: {
			__typename: 'Metric',
			value: 23
		},
		bounceRateMetric: {
			__typename: 'Metric',
			value: 0.23
		},
		dataSourceId: '123123',
		entrancesMetric: {
			__typename: 'Metric',
			value: 56
		},
		exitRateMetric: {
			__typename: 'Metric',
			value: 0.53
		},
		viewsMetric: {__typename: 'Metric', value: 243.0},
		visitorsMetric: {
			__typename: 'Metric',
			value: 45.0
		}
	}
];

describe('Individuals Dashboard Individuals Interest Details', () => {
	afterEach(cleanup);

	it('renders', async () => {
		const {getByRole} = render(
			<WorkspacePage
				channelId='321321'
				groupId='23'
				params={{interestId: 'test'}}
			>
				<InterestDetails
					router={{
						params: {
							channelId: '321321',
							groupId: '23',
							interestId: 'test'
						},
						query: {
							delta: '2',
							page: '1',
							rangeEnd: null,
							rangeKey: '30',
							rangeStart: null
						}
					}}
				/>
			</WorkspacePage>,
			{
				apolloMocks: [
					mockPreferenceReq(),
					mockTouchpointsReq(mockItems, {size: 2}),
					mockTimeRangeReq()
				]
			}
		);

		await waitForLoading(document.body);

		expect(getByRole('link', {name: /^back to interests$/i})).toHaveAttribute(
			'href',
			'/individuals-interests?rangeKey=30'
		);
	});
});
