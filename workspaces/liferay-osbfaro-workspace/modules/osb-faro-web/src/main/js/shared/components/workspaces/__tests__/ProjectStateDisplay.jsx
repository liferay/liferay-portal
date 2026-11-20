jest.mock(
	'shared/components/workspaces/ErrorDisplay',
	() =>
		({errorType, ldpEnabled}) =>
			`WorkspacesErrorDisplay ${errorType} ${ldpEnabled}`
);

import ProjectStateDisplay from '../ProjectStateDisplay';
import React from 'react';
import {ProjectStates} from 'shared/util/constants';
import {render, screen} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

describe('ProjectStateDisplay', () => {
	it.each`
		state                        | ldpEnabled
		${ProjectStates.Maintenance} | ${false}
		${ProjectStates.Unavailable} | ${true}
	`(
		'passes the project plan through to the $state screen',
		({ldpEnabled, state}) => {
			render(
				<WorkspacePage ldpEnabled={ldpEnabled}>
					<ProjectStateDisplay project={{groupId: '23', state}} />
				</WorkspacePage>
			);

			expect(
				screen.getByText(`WorkspacesErrorDisplay ${state} ${ldpEnabled}`)
			).toBeInTheDocument();
		}
	);
});
