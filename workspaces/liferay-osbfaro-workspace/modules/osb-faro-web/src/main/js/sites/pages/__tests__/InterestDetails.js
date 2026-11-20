import InterestDetails from '../InterestDetails';
import React from 'react';
import {render} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

describe('Sites Dashboard InterestDetails', () => {
	it('render', () => {
		const {container} = render(
			<WorkspacePage
				channelId="456"
				groupId="123"
				params={{interestId: 'Liferay', rangeKey: '30'}}
			>
				<InterestDetails
					channelName="Test Channel"
					router={{
						params: {channelId: '456', groupId: '123'},
						query: {rangeKey: '30'},
					}}
				/>
			</WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});
});
