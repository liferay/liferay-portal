import React from 'react';
import Touchpoints from '../Touchpoints';
import {mockPreferenceReq, mockTimeRangeReq} from 'test/graphql-data';
import {render} from 'test/render';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

describe('Sites Dashboard Touchpoints Page', () => {
	it('render', async () => {
		const {container} = render(
			<WorkspacePage>
				<Touchpoints router={{params: {}, query: {}}} />
			</WorkspacePage>,
			{
				addTypename: false,
				apolloMocks: [mockTimeRangeReq(), mockPreferenceReq()],
			}
		);

		await waitForLoadingToBeRemoved(container);

		expect(container).toMatchSnapshot();
	});
});
