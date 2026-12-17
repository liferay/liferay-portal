import ClayLinkProvider from 'shared/components/ClayLinkProvider';
import React from 'react';
import TouchpointProfile, {ACCOUNTS_TAB_ID} from '../TouchpointProfile';
import {render, screen} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/context/dataSources', () => ({
	useDataSources: () => ({empty: false})
}));

jest.mock('shared/hooks/useAccountFilter', () => ({
	useAccountFilter: () => ({
		accountId: null,
		accountName: null,
		setAccount: jest.fn()
	})
}));

jest.mock('shared/hooks/useSegmentFilter', () => ({
	useSegmentFilter: () => ({
		segmentId: null,
		segmentName: null,
		setSegment: jest.fn()
	})
}));

jest.mock('shared/hooks/useQueryRangeSelectors', () => ({
	useQueryRangeSelectors: () => ({})
}));

const HTTPS_TOUCHPOINT = 'https://www.liferay.com/home';
const SCRIPT_TOUCHPOINT = 'javascript:alert(1)';

const renderTouchpointProfile = touchpoint =>
	render(
		<WorkspacePage>
			<ClayLinkProvider>
				<TouchpointProfile
					renderContent={() => null}
					router={{
						params: {
							channelId: '1',
							groupId: '2',
							title: 'Page title',
							touchpoint
						},
						query: {}
					}}
					tabId={ACCOUNTS_TAB_ID}
				/>
			</ClayLinkProvider>
		</WorkspacePage>
	);

describe('TouchpointProfile', () => {
	it('renders the touchpoint as a link when it is an http URL', () => {
		renderTouchpointProfile(encodeURIComponent(HTTPS_TOUCHPOINT));

		expect(screen.getByText(HTTPS_TOUCHPOINT)).toHaveAttribute(
			'href',
			HTTPS_TOUCHPOINT
		);
	});

	it('renders the touchpoint without href when it is not an http URL', () => {
		renderTouchpointProfile(encodeURIComponent(SCRIPT_TOUCHPOINT));

		const link = screen.getByText(SCRIPT_TOUCHPOINT);

		expect(link).not.toHaveAttribute('href');
		expect(link).not.toHaveAttribute('target');
	});
});
