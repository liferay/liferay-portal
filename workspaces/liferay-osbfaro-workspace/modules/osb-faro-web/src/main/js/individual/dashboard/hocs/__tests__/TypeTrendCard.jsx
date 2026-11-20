import React from 'react';
import TypeTrendCard from '../TypeTrendCard';
import {mockIndividualMetricsReq} from 'test/graphql-data';
import {render, screen} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

describe('TypeTrendCard', () => {
	it('should show the total, known and anonymous individuals of the channel', async () => {
		render(
			<WorkspacePage channelId='123123'>
				<TypeTrendCard />
			</WorkspacePage>,
			{apolloMocks: [mockIndividualMetricsReq()]}
		);

		expect(await screen.findByText(/^total individuals$/i)).toBeInTheDocument();
		expect(screen.getByText(/^known$/i)).toBeInTheDocument();
		expect(screen.getByText(/^anonymous$/i)).toBeInTheDocument();
	});
});
