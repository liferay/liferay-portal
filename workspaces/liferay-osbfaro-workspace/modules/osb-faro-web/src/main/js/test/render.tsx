import mockStore from 'test/mock-store';
import React from 'react';
import {MockedProvider, MockedResponse} from '@apollo/client/testing';
import {ChannelContext} from 'shared/context/channel';
import {InitialEntry, MemoryRouter, Route, Routes} from 'react-router-dom';
import {mockChannelContext} from 'test/mock-channel-context';
import {Provider} from 'react-redux';
import {
	render as testingLibraryRender,
	RenderOptions,
	RenderResult,
} from '@testing-library/react';
import {Store} from 'redux';

export * from '@testing-library/react';

type ChannelContextValue = React.ContextType<typeof ChannelContext>;

export interface IRenderOptions extends RenderOptions {
	addTypename?: boolean;
	apolloMocks?: ReadonlyArray<MockedResponse>;
	channel?: ChannelContextValue;
	path?: string;
	route?: InitialEntry;
	store?: Store<unknown>;
	storeData?: unknown;
}

export function render(
	ui: React.ReactElement,
	{
		addTypename,
		apolloMocks = [],
		channel = mockChannelContext() as unknown as ChannelContextValue,
		path,
		route = '/',
		store: storeOption,
		storeData,
		wrapper: InnerWrapper = React.Fragment,
		...renderOptions
	}: IRenderOptions = {}
): RenderResult & {store: Store<unknown>} {
	const store: Store<unknown> = storeOption ?? mockStore(storeData);

	const Wrapper = ({children}: {children: React.ReactNode}) => (
		<Provider store={store}>
			<MockedProvider addTypename={addTypename} mocks={apolloMocks}>
				<MemoryRouter initialEntries={[route]}>
					<ChannelContext.Provider value={channel}>
						{path ? (
							<Routes>
								<Route
									element={
										<InnerWrapper>{children}</InnerWrapper>
									}
									path={path}
								/>
							</Routes>
						) : (
							<InnerWrapper>{children}</InnerWrapper>
						)}
					</ChannelContext.Provider>
				</MemoryRouter>
			</MockedProvider>
		</Provider>
	);

	return {
		...testingLibraryRender(ui, {...renderOptions, wrapper: Wrapper}),
		store,
	};
}
