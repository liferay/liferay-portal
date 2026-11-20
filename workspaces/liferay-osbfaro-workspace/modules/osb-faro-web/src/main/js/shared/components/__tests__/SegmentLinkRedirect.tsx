jest.mock('shared/pages/ErrorPage', () => () => 'ErrorPage');

import * as API from 'shared/api';
import React from 'react';
import SegmentLinkRedirect from '../SegmentLinkRedirect';
import {act, render, screen, waitFor} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

const renderSegment = ({
	params = {},
}: {
	params?: {[name: string]: string};
} = {}) =>
	render(
		<WorkspacePage groupId="23" params={{id: '456', ...params}}>
			<SegmentLinkRedirect>{'segment profile'}</SegmentLinkRedirect>
		</WorkspacePage>
	);

describe('SegmentLinkRedirect', () => {
	const {location} = window;

	const replace = jest.fn();

	beforeEach(() => {
		jest.clearAllMocks();

		Object.defineProperty(window, 'location', {
			configurable: true,
			value: {
				...location,
				href: 'http://localhost/web/workspace-23/segment-membership?id=456',
				replace,
			},
		});
	});

	afterEach(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: location,
		});
	});

	it('renders the segment when the link names a channel', () => {
		renderSegment({params: {channelId: '789'}});

		expect(screen.getByText('segment profile')).toBeInTheDocument();
		expect(API.individualSegment.fetch).not.toHaveBeenCalled();
	});

	it('adds the channel of the segment to a link without one, keeping its page', async () => {
		(API.individualSegment.fetch as jest.Mock).mockReturnValueOnce(
			Promise.resolve({channelId: '123', id: '456'})
		);

		renderSegment();

		await waitFor(() =>
			expect(replace).toHaveBeenCalledWith(
				'/web/workspace-23/segment-membership?id=456&channelId=123'
			)
		);
		expect(API.individualSegment.fetch).toHaveBeenCalledWith({
			groupId: '23',
			segmentId: '456',
		});
	});

	it('renders the segment of the selected channel without replacing a link without a channel', async () => {
		(API.individualSegment.fetch as jest.Mock).mockReturnValueOnce(
			Promise.resolve({channelId: '321', id: '456'})
		);

		renderSegment();

		expect(await screen.findByText('segment profile')).toBeInTheDocument();
		expect(replace).not.toHaveBeenCalled();
	});

	it('renders the error page when the segment cannot be loaded', async () => {
		(API.individualSegment.fetch as jest.Mock).mockReturnValueOnce(
			Promise.reject({})
		);

		renderSegment();

		expect(await screen.findByText('ErrorPage')).toBeInTheDocument();
		expect(replace).not.toHaveBeenCalled();
	});

	it('renders the error page for a segment without a channel', async () => {
		(API.individualSegment.fetch as jest.Mock).mockReturnValueOnce(
			Promise.resolve({channelId: null, id: '456'})
		);

		renderSegment();

		expect(await screen.findByText('ErrorPage')).toBeInTheDocument();
		expect(replace).not.toHaveBeenCalled();
	});

	it('does not redirect once the user has left the page while the segment loads', async () => {
		let resolveSegment: (segment: {
			channelId: string;
			id: string;
		}) => void = () => undefined;

		(API.individualSegment.fetch as jest.Mock).mockReturnValueOnce(
			new Promise((resolve) => {
				resolveSegment = resolve;
			})
		);

		const {unmount} = renderSegment();

		unmount();

		await act(async () => {
			resolveSegment({channelId: '123', id: '456'});
		});

		expect(replace).not.toHaveBeenCalled();
	});
});
