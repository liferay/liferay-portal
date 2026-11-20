import {useDataSources} from 'shared/context/dataSources';
import Interests from '../Interests';
import React from 'react';
import {cleanup, render} from 'test/render';
import {mockEmptyState, mockSuccessState} from 'test/__mocks__/mock-objects';
import {mockIndividualInterestsReq} from 'test/graphql-data';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/context/dataSources', () => ({
	...jest.requireActual('shared/context/dataSources'),
	useDataSources: jest.fn(),
}));

const renderInterests = () =>
	render(
		<WorkspacePage channelId='456' groupId='123'>
			<Interests />
		</WorkspacePage>,
		{
			apolloMocks: [
				mockIndividualInterestsReq(defaultVars => ({
					...defaultVars,
					id: undefined,
					keywords: '',
					size: 2
				}))
			]
		}
	);

describe('Individuals Dashboard Individuals Interests', () => {
	afterEach(cleanup);

	it('renders', async () => {
		useDataSources.mockReturnValue(mockSuccessState);

		const {getByText} = renderInterests();

		await waitForLoadingToBeRemoved(document.body);

		jest.runAllTimers();

		expect(getByText(/^interest topics$/i)).toBeInTheDocument();
	});

	it('renders with data source empty state', () => {
		useDataSources.mockReturnValue(mockEmptyState);

		const {getByText} = renderInterests();

		expect(
			getByText(/^no sites have been synced from data sources$/i)
		).toBeInTheDocument();
	});
});
