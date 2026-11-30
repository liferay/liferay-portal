import AppShell from '../AppShell';
import React from 'react';
import {fromJS} from 'immutable';
import {mockProject} from 'test/data';
import {Project} from 'shared/util/records';
import {render} from '@testing-library/react';
import {syncAIHubChatbot} from 'shared/util/ai-hub-chatbot';
import {useSelector} from 'react-redux';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('react-redux', () => ({
	useSelector: jest.fn(),
}));

jest.mock('shared/util/ai-hub-chatbot', () => ({
	syncAIHubChatbot: jest.fn(),
}));

jest.mock('shared/util/pendo', () => ({
	...jest.requireActual('shared/util/pendo'),
	Pendo: jest.fn().mockImplementation(() => ({
		getUserConsent: jest.fn(),
		initialize: jest.fn(),
	})),
}));

const renderAppShell = (friendlyURL: string | null) => {
	(useSelector as jest.Mock).mockReturnValue(
		new Project(fromJS(mockProject(23, {friendlyURL})))
	);

	render(
		<WorkspacePage>
			<AppShell groupId="23">
				<div />
			</AppShell>
		</WorkspacePage>
	);
};

describe('AppShell', () => {
	afterEach(() => {
		jest.clearAllMocks();
	});

	it('syncs the chatbot with the friendly URL of the workspace', () => {
		renderAppShell('/liferay.com');

		expect(syncAIHubChatbot).toHaveBeenCalledWith('liferay.com');
	});

	it('syncs the chatbot with the group ID of a workspace without a friendly URL', () => {
		renderAppShell(null);

		expect(syncAIHubChatbot).toHaveBeenCalledWith('23');
	});
});
