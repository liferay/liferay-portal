import * as API from 'shared/api';
import * as data from 'test/data';
import React from 'react';
import WorkspaceListItem from '../ListItem';
import {cleanup, fireEvent, render} from '@testing-library/react';
import {ProjectStates} from 'shared/util/constants';
import {waitForLoadingToBeRemoved} from 'test/helpers';

describe('WorkspaceListItem', () => {
	afterEach(cleanup);

	it('should render', () => {
		const {container} = render(
			<WorkspaceListItem
				accountName=''
				projectState={ProjectStates.Ready}
			/>
		);

		expect(container).toMatchSnapshot();
	});

	it('should render a workspace item as enabled if is unavailable and the user clicks the item to reload and it then changes to available', async () => {
		API.projects.fetch.mockImplementationOnce(() =>
			Promise.resolve(data.mockProject('23'))
		);

		const {container, getByText, queryByText} = render(
			<WorkspaceListItem projectState={ProjectStates.Unavailable} />
		);

		const button = getByText(/^workspace unavailable; click to reload\.$/i);

		expect(button).toBeInTheDocument();

		fireEvent.click(button);

		jest.runAllTimers();

		await waitForLoadingToBeRemoved(container);

		expect(
			queryByText(/^workspace unavailable; click to reload\.$/i)
		).toBeNull();
	});

	it('should render a workspace with projects you can join', () => {
		const {getByText} = render(
			<WorkspaceListItem
				isJoinableProjects
				projectState={ProjectStates.Ready}
			/>
		);

		expect(getByText(/^request access$/i)).toBeInTheDocument();
	});

	it('should render a workspace with a deactivated project', () => {
		const {getByText} = render(
			<WorkspaceListItem projectState={ProjectStates.Deactivated} />
		);
		expect(getByText(/^activate$/i)).toBeInTheDocument();
	});

	it('should render contact sales and the Analytics Cloud limit message when hasLimitReached and ldpEnabled is false', () => {
		const {getByText} = render(
			<WorkspaceListItem
				hasLimitReached
				projectState={ProjectStates.Ready}
			/>
		);

		expect(
			getByText(
				/^access to analytics cloud has been restricted because your workspace has reached the known individuals or page view limit\. please contact sales to proceed\.$/i
			)
		).toBeInTheDocument();

		expect(getByText(/^contact sales$/i)).toBeInTheDocument();
	});

	it('should render the Liferay Data Platform limit message when hasLimitReached and ldpEnabled is true', () => {
		const {getByText} = render(
			<WorkspaceListItem
				hasLimitReached
				ldpEnabled
				projectState={ProjectStates.Ready}
			/>
		);

		expect(
			getByText(
				/^access to liferay data platform has been restricted because your workspace has reached the known individuals or page view limit\. please contact sales to proceed\.$/i
			)
		).toBeInTheDocument();
	});
});
