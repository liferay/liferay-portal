import mockStore from 'test/mock-store';
import React from 'react';
import {MockedProvider, MockedResponse} from '@apollo/client/testing';
import {ChannelContext} from 'shared/context/channel';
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
	store?: Store<unknown>;
	storeData?: unknown;
}

export function render(
	ui: React.ReactElement,
	{
		addTypename,
		apolloMocks = [],
		channel = mockChannelContext() as unknown as ChannelContextValue,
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
				<ChannelContext.Provider value={channel}>
					<InnerWrapper>{children}</InnerWrapper>
				</ChannelContext.Provider>
			</MockedProvider>
		</Provider>
	);

	return {
		...testingLibraryRender(ui, {...renderOptions, wrapper: Wrapper}),
		store,
	};
}
