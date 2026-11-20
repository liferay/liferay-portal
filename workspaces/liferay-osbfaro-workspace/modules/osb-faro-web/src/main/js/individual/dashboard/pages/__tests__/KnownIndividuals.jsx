import {useDataSources} from 'shared/context/dataSources';
import * as API from 'shared/api';
import KnownIndividuals from '../KnownIndividuals';
import React from 'react';
import {cleanup, render} from 'test/render';
import {mockEmptyState, mockSuccessState} from 'test/__mocks__/mock-objects';
import {RangeKeyTimeRanges} from 'shared/util/constants';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/context/dataSources', () => ({
	...jest.requireActual('shared/context/dataSources'),
	useDataSources: jest.fn(),
}));

const renderKnownIndividuals = () =>
	render(
		<WorkspacePage channelId='321321' groupId='23'>
			<KnownIndividuals />
		</WorkspacePage>
	);

describe('Individuals Dashboard KnownIndividuals List', () => {
	afterEach(cleanup);

	it('renders', async () => {
		useDataSources.mockReturnValue(mockSuccessState);

		const {container} = renderKnownIndividuals();

		await waitForLoadingToBeRemoved(container);

		jest.runAllTimers();

		expect(
			container.querySelector(
				'.individuals-dashboard-known-individuals-root'
			)
		).toBeInTheDocument();
	});

	it('renders with data source empty state', () => {
		useDataSources.mockReturnValue(mockEmptyState);

		const {getByText} = renderKnownIndividuals();

		expect(getByText(/^no data sources are connected$/i)).toBeInTheDocument();
	});

	it('searches with the last year range key', async () => {
		useDataSources.mockReturnValue(mockSuccessState);

		const {container} = renderKnownIndividuals();

		await waitForLoadingToBeRemoved(container);

		jest.runAllTimers();

		expect(API.individuals.search).toHaveBeenCalledWith(
			expect.objectContaining({
				rangeKey: RangeKeyTimeRanges.LastYear,
			})
		);
	});
});
