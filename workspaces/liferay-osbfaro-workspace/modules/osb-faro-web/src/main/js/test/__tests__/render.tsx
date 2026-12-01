import React from 'react';
import {createStore} from 'redux';
import {mockStoreData} from 'test/mock-store';
import {render, screen} from 'test/render';
import {useLocation, useParams} from 'react-router-dom';
import {useSelector} from 'react-redux';

describe('render', () => {
	it('should render the wrapper inside the app providers', () => {
		render(<span />, {
			route: '/workspace/23',
			wrapper: ({children}) => (
				<>
					{useLocation().pathname}

					{children}
				</>
			),
		});

		expect(screen.getByText('/workspace/23')).toBeInTheDocument();
	});

	it('should let the wrapper read the params of the matched path', () => {
		render(<span />, {
			path: '/workspace/:groupId',
			route: '/workspace/23',
			wrapper: ({children}) => (
				<>
					{useParams().groupId}

					{children}
				</>
			),
		});

		expect(screen.getByText('23')).toBeInTheDocument();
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
