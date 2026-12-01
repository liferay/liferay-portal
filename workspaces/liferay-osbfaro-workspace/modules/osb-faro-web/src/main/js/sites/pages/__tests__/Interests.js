import configureStore from 'shared/store/store-dev';
import Interests from '../Interests';
import React from 'react';
import {mockPreferenceReq, mockTimeRangeReq} from 'test/graphql-data';
import {render, screen} from 'test/render';
import {Routes} from 'shared/util/router';
import {waitForLoadingToBeRemoved} from 'test/helpers';

const renderInterests = (options) =>
	render(<Interests router={{params: {groupId: '23'}, query: {}}} />, {
		apolloMocks: [mockTimeRangeReq(), mockPreferenceReq()],
		path: `${Routes.SITES_INTERESTS}/*`,
		route: '/workspace/23/sites/interests',
		store: configureStore(),
		...options,
	});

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
