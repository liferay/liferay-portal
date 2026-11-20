import BlockList from '../BlockList';
import client from 'shared/apollo/client';
import mockStore from 'test/mock-store';
import React from 'react';
import {ApolloProvider} from '@apollo/client';
import {Provider} from 'react-redux';
import {render, screen} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

describe('BlockList', () => {
	it('should render', () => {
		const {container} = render(
			<ApolloProvider client={client}>
				<Provider store={mockStore()}>
					<WorkspacePage channelId='456' groupId='2000'>
						<BlockList groupId='23' />
					</WorkspacePage>
				</Provider>
			</ApolloProvider>
		);

		expect(container).toMatchSnapshot();
	});

	it('shows the Liferay Data Platform description for an LDP workspace', () => {
		render(
			<ApolloProvider client={client}>
				<Provider store={mockStore()}>
					<WorkspacePage channelId='456' groupId='2000' ldpEnabled>
						<BlockList groupId='23' />
					</WorkspacePage>
				</Provider>
			</ApolloProvider>
		);

		expect(
			screen.getByText(
				/^blocked events are not processed by liferay data platform\.$/i
			)
		).toBeInTheDocument();
	});
});
