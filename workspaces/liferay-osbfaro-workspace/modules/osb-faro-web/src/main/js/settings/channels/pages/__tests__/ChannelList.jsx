import * as API from 'shared/api';
import * as data from 'test/data';
import ChannelList from '../ChannelList';
import mockStore, {mockStoreData} from 'test/mock-store';
import React from 'react';
import {cleanup, render, screen} from '@testing-library/react';
import {Provider} from 'react-redux';
import {TimeZone} from 'shared/util/records';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';
import {mockCurrentUser} from 'test/mock-page-context';
import {UserRoleNames} from 'shared/util/constants';

const defaultProps = {
	groupId: '23'
};

const Wrapper = ({children, ldpEnabled, store = mockStore()}) => (
	<Provider store={store}>
		<WorkspacePage friendlyURL='/properties' ldpEnabled={ldpEnabled}>
			{children}
		</WorkspacePage>
	</Provider>
);

describe('Channels List', () => {
	afterEach(cleanup);

	it('should list the properties of the workspace', async () => {
		API.channels.search.mockReturnValue(
			Promise.resolve(data.mockChannels())
		);

		render(
			<Wrapper>
				<ChannelList {...defaultProps} />
			</Wrapper>
		);

		await waitForLoadingToBeRemoved();

		expect(screen.getByText(/^liferay dxp$/i)).toBeInTheDocument();
		expect(screen.getByText('643280225365059871')).toBeInTheDocument();
	});

	it('should not render add button if user is not an admin', async () => {
		mockCurrentUser({roleName: UserRoleNames.Member});

		const memberStore = mockStore();

		API.channels.search.mockReturnValue(
			Promise.resolve(data.mockChannels())
		);

		render(
			<Wrapper store={memberStore}>
				<ChannelList {...defaultProps} />
			</Wrapper>
		);

		await waitForLoadingToBeRemoved();

		expect(screen.queryByText(/^new property$/i)).toBeNull();
	});

	it('should show the number of synced sites for each property', async () => {
		API.channels.search.mockReturnValue(
			Promise.resolve(data.mockChannels())
		);

		render(
			<Wrapper>
				<ChannelList {...defaultProps} />
			</Wrapper>
		);

		await waitForLoadingToBeRemoved();

		expect(screen.getByText(/^sites$/i)).toBeInTheDocument();
		expect(screen.getByText('6')).toBeInTheDocument();
	});

	it('should check if actions "DELETE" and "CLEAR DATA" are displayed in the ellipsis and its icons', async () => {
		API.channels.search.mockReturnValue(
			Promise.resolve(data.mockChannels())
		);

		const {container} = render(
			<Wrapper>
				<ChannelList {...defaultProps} />
			</Wrapper>
		);

		await waitForLoadingToBeRemoved();

		// In some environments or screen sizes, RowActions might render quick actions as buttons
		// If they are in an ellipsis, we would need to click it first.
		// Let's check if the buttons are present.

		const clearDataBtn = screen.getByRole('button', {
			name: /clear data/i
		});

		const deleteBtn = screen.getByRole('button', {
			name: /delete/i
		});

		expect(clearDataBtn).toBeInTheDocument();
		expect(deleteBtn).toBeInTheDocument();

		const clearDataIcon = container.querySelector('svg.lexicon-icon-magic');

		const deleteIcon = container.querySelector('svg.lexicon-icon-trash');

		expect(clearDataIcon).toBeInTheDocument();
		expect(deleteIcon).toBeInTheDocument();
	});
});

describe('ChannelList', () => {
	afterEach(cleanup);

	it('renders the date added in the workspace time zone', async () => {
		API.channels.search.mockReturnValue(
			Promise.resolve({
				...data.mockChannels(),
				items: [
					{
						...data.mockChannels().items[0],
						createTime: Date.UTC(2026, 5, 10, 1, 30)
					}
				]
			})
		);

		render(
			<Wrapper
				store={mockStore(
					mockStoreData.setIn(
						['projects', '23', 'data', 'timeZone'],
						new TimeZone({timeZoneId: 'America/Recife'})
					)
				)}
			>
				<ChannelList {...defaultProps} />
			</Wrapper>
		);

		expect(await screen.findByText('Jun 9, 2026')).toBeInTheDocument();
	});

	it.each([
		[false, /^analytics cloud allows for customized user access settings/i],
		[true, /^liferay data platform allows for customized user access settings/i],
	])(
		'names the product in the description when ldpEnabled is %s',
		async (ldpEnabled, text) => {
			API.channels.search.mockReturnValue(
				Promise.resolve(data.mockChannels())
			);

			render(
				<Wrapper ldpEnabled={ldpEnabled}>
					<ChannelList {...defaultProps} />
				</Wrapper>
			);

			expect(await screen.findByText(text)).toBeInTheDocument();
		}
	);
});
