jest.mock('../event-analysis-editor', () => ({
	__esModule: true,
	default: jest.fn(() => 'event analysis editor')
}));

jest.mock('shared/components/download-report/DownloadPDFReport', () => ({
	__esModule: true,
	ReportContainer: jest.requireActual(
		'shared/components/download-report/DownloadPDFReport'
	).ReportContainer,
	default: () => null
}));

jest.mock('shared/components/NavigationWarning', () => () => null);

jest.mock('shared/components/modals/LoadingModal', () => ({title}) => (
	<div data-testid='loading-modal'>{title}</div>
));

import BaseEventAnalysisPage from '../BaseEventAnalysisPage';
import DataSourcesProvider from 'shared/context/dataSources';
import EventAnalysisEditor from '../event-analysis-editor';
import mockStore, {mockStoreData} from 'test/mock-store';
import React from 'react';
import {CreateEventAnalysisMutation} from 'event-analysis/queries/EventAnalysisQuery';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {MockedProvider} from '@apollo/client/testing';
import {Provider} from 'react-redux';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {UserRoleNames} from 'shared/util/constants';

const EVENT = {displayName: 'Page Viewed', id: '1', name: 'pageViewed'};

const renderPage = (
	response = {result: {data: {createEventAnalysis: {id: '1'}}}}
) =>
	render(
		<Provider store={mockStore(mockStoreData)}>
			<MockedProvider
				addTypename={false}
				mocks={[
					{
						request: {query: CreateEventAnalysisMutation},
						variableMatcher: () => true,
						...response
					}
				]}
			>
				<WorkspacePage
					channelId="1"
					friendlyURL="/edit-event-analysis"
					groupId="23"
				>
					<DataSourcesProvider groupId="23">
						<BaseEventAnalysisPage event={EVENT} />
					</DataSourcesProvider>
				</WorkspacePage>
			</MockedProvider>
		</Provider>
	);

const saveAnalysis = () => {
	fireEvent.change(screen.getByLabelText(/^title/i), {
		target: {value: 'My Analysis'}
	});

	fireEvent.click(screen.getByText(/^save analysis$/i));
};

describe('BaseEventAnalysisPage', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		mockCurrentUser();

		EventAnalysisEditor.mockImplementation(() => 'event analysis editor');
	});

	it('shows the creating title while saving a new analysis and then goes to the list', async () => {
		renderPage();

		saveAnalysis();

		expect(await screen.findByTestId('loading-modal')).toHaveTextContent(
			/creating\.\.\./i
		);

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith('/events')
		);
	});

	it.each([
		[
			'an error without a message key',
			{
				result: {
					data: {createEventAnalysis: null},
					errors: [{message: 'An unexpected error occurred.'}]
				}
			},
			'danger',
			'An unexpected error occurred.'
		],
		[
			'a network error',
			{error: new Error('Failed to fetch')},
			'danger',
			'An unexpected error occurred.'
		],
		[
			'a name that is already used',
			{
				result: {
					data: {createEventAnalysis: null},
					errors: [
						{
							message: 'Name is already used',
							messageKey: 'name-is-already-used'
						}
					]
				}
			},
			'warning',
			'This analysis name is currently in use. Please try a different one.'
		]
	])(
		'shows an alert and stays on the page when saving fails with %s',
		async (_, response, type, message) => {
			renderPage(response);

			saveAnalysis();

			await waitFor(() =>
				expect(Liferay.Util.openToast).toHaveBeenCalledWith(
					expect.objectContaining({message, type})
				)
			);

			await waitFor(() =>
				expect(
					screen.queryByTestId('loading-modal')
				).not.toBeInTheDocument()
			);

			expect(Liferay.Util.navigate).not.toHaveBeenCalled();
		}
	);

	it.each([
		[
			UserRoleNames.Administrator,
			'Usage limit exceeded. Please contact your sales representative to upgrade the plan.'
		],
		[
			UserRoleNames.Owner,
			'Usage limit exceeded. Please contact your sales representative to upgrade the plan.'
		],
		[
			UserRoleNames.Member,
			'Usage limit exceeded. Please contact your workspace administrator to upgrade the plan.'
		]
	])(
		'tells a user with the role %s who to contact when the usage limit is reached',
		async (roleName, message) => {
			mockCurrentUser({roleName});

			renderPage({
				result: {
					data: {createEventAnalysis: null},
					errors: [
						{
							message: 'An unexpected error occurred.',
							messageKey: 'feature-usage-limit-exceeded'
						}
					]
				}
			});

			saveAnalysis();

			await waitFor(() =>
				expect(Liferay.Util.openToast).toHaveBeenCalledWith(
					expect.objectContaining({message, type: 'warning'})
				)
			);
		}
	);

	it('does not rerender the editor while typing the title', async () => {
		renderPage();

		const editorRenders = EventAnalysisEditor.mock.calls.length;

		const title = screen.getByLabelText(/^title/i);

		fireEvent.change(title, {target: {value: 'M'}});
		fireEvent.change(title, {target: {value: 'My'}});

		await waitFor(() => expect(title).toHaveValue('My'));

		expect(EventAnalysisEditor.mock.calls.length).toBe(editorRenders);
	});

	it('lets the report download wait for the editor to load', () => {
		EventAnalysisEditor.mockImplementation(() => (
			<span className="loading-animation" />
		));

		renderPage();

		expect(
			document.querySelector('.page-container .loading-animation')
		).toBeInTheDocument();
	});

	it('places the title and the editor in the BaseEditPage main content region', () => {
		renderPage();

		const main = screen
			.getByText('event analysis editor')
			.closest('.base-edit-page-main');

		expect(main).toContainElement(screen.getByLabelText(/^title/i));
	});
});
