import React from 'react';
import {createStore} from 'redux';
import {mockChannel} from 'test/data';
import {mockStoreData} from 'test/mock-store';
import {render, screen} from 'test/render';
import {useChannelContext} from 'shared/context/channel';
import {useSelector} from 'react-redux';

describe('render', () => {
	it('should render the wrapper inside the app providers', () => {
		render(<span />, {
			wrapper: ({children}) => (
				<>
					{useChannelContext().selectedChannel?.name}

					{children}
				</>
			),
		});

		expect(screen.getByText(mockChannel().name)).toBeInTheDocument();
	});

	it('should use the store over the store data', () => {
		const StoreState = () => <>{useSelector((state: string) => state)}</>;

		render(<StoreState />, {
			store: createStore(() => 'from the store'),
			storeData: mockStoreData,
		});

		expect(screen.getByText('from the store')).toBeInTheDocument();
	});
});
