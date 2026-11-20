import Interests from '../Interests';
import React from 'react';
import {mockIndividualInterestsReq} from 'test/graphql-data';
import {render} from 'test/render';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

describe('Interests', () => {
	it('renders', async () => {
		const {getByRole, getByText} = render(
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

		await waitForLoadingToBeRemoved(document.body);

		jest.runAllTimers();

		expect(getByText(/^interest topics$/i)).toBeInTheDocument();
		expect(getByRole('link', {name: 'mesh'})).toHaveAttribute(
			'href',
			'/individuals-interest?interestId=mesh'
		);
	});
});
