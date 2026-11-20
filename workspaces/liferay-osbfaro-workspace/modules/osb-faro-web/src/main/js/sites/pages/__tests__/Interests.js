import configureStore from 'shared/store/store-dev';
import Interests from '../Interests';
import React from 'react';
import {mockPreferenceReq, mockTimeRangeReq} from 'test/graphql-data';
import {render, screen} from 'test/render';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const renderInterests = (options) =>
	render(
		<WorkspacePage friendlyURL="/site-interests">
			<Interests router={{params: {groupId: '23'}, query: {}}} />
		</WorkspacePage>,
		{
			apolloMocks: [mockTimeRangeReq(), mockPreferenceReq()],
			store: configureStore(),
			...options,
		}
	);

describe('Sites Dashboard Interests', () => {
	it('render', async () => {
		const {container} = renderInterests();

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});

	it('leaves out the channel title while no channel is selected', async () => {
		renderInterests({channel: {channels: [], selectedChannel: null}});

		await waitForLoadingToBeRemoved();

		expect(
			screen.getByRole('button', {name: /^last 30 days$/i})
		).toBeInTheDocument();
		expect(
			screen.queryByText(/^interest topics on/i)
		).not.toBeInTheDocument();
	});
});
