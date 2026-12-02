import Dashboard, {OVERVIEW_TAB_ID} from '../index';
import DataSourcesProvider from 'shared/context/dataSources';
import React from 'react';
import {cleanup, render} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

const navigationItems = [
	{active: true, href: '/individuals', label: 'Overview'},
	{href: '/known-individuals', label: 'Known Individuals'},
	{href: '/individuals-interests', label: 'Interests'},
	{href: '/individuals-distribution', label: 'Distribution'}
];

describe('Individuals Dashboard', () => {
	afterEach(cleanup);

	it('renders', () => {
		const {container} = render(
			<WorkspacePage
				channelId='456'
				groupId='123'
				navigationItems={navigationItems}
			>
				<DataSourcesProvider groupId='123'>
					<Dashboard tabId={OVERVIEW_TAB_ID} />
				</DataSourcesProvider>
			</WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});
});
