import ActiveIndividualsCard from '../ActiveIndividualsCard';
import React from 'react';
import {render} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

describe('ActiveIndividualsCard', () => {
	it('should render', () => {
		const {container} = render(
			<WorkspacePage channelId='456' params={{rangeKey: '30'}}>
				<ActiveIndividualsCard />
			</WorkspacePage>
		);
		expect(container).toMatchSnapshot();
	});
});
