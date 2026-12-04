/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React, {useState} from 'react';

import URLSelector from '../../src/main/resources/META-INF/resources/item_selector/URLSelector';

function ControlledURLSelector({
	onURLChange = jest.fn(),
}: {
	onURLChange?: jest.Mock;
}) {
	const [url, setURL] = useState('');

	return (
		<URLSelector
			onURLChange={(nextURL, isValid) => {
				setURL(nextURL);
				onURLChange(nextURL, isValid);
			}}
			url={url}
		/>
	);
}

describe('URLSelector', () => {
	describe('getByLabel', () => {
		it('renders the label, placeholder, and helper text when url is empty', () => {
			render(<URLSelector onURLChange={jest.fn()} url="" />);

			expect(
				screen.getByLabelText('external-image-url')
			).toBeInTheDocument();

			expect(
				screen.getByPlaceholderText('https://example.com/photo.jpg')
			).toBeInTheDocument();

			expect(
				screen.getByText('direct-link-to-a-publicly-reachable-image')
			).toBeInTheDocument();
		});
	});

	describe('validation', () => {
		it('shows no error when the url is empty', () => {
			render(<URLSelector onURLChange={jest.fn()} url="" />);

			expect(
				screen.queryByText(
					'enter-a-full-url-starting-with-http-or-https'
				)
			).not.toBeInTheDocument();
		});

		it('shows a validation error for a non-empty invalid url', () => {
			render(<URLSelector onURLChange={jest.fn()} url="not-a-url" />);

			expect(
				screen.getByText('enter-a-full-url-starting-with-http-or-https')
			).toBeInTheDocument();
		});

		it('shows no validation error for a valid url', () => {
			render(
				<URLSelector
					onURLChange={jest.fn()}
					url="https://example.com/photo.jpg"
				/>
			);

			expect(
				screen.queryByText(
					'enter-a-full-url-starting-with-http-or-https'
				)
			).not.toBeInTheDocument();
		});
	});

	describe('onURLChange callback', () => {
		it('calls onURLChange with isValid=false for an invalid url', async () => {
			const user = userEvent.setup();
			const onURLChange = jest.fn();

			render(<ControlledURLSelector onURLChange={onURLChange} />);

			await user.type(
				screen.getByLabelText('external-image-url'),
				'not-a-url'
			);

			expect(onURLChange).toHaveBeenLastCalledWith('not-a-url', false);
		});

		it('calls onURLChange with isValid=true for a valid url', async () => {
			const user = userEvent.setup();
			const onURLChange = jest.fn();

			render(<ControlledURLSelector onURLChange={onURLChange} />);

			await user.type(
				screen.getByLabelText('external-image-url'),
				'https://example.com/photo.jpg'
			);

			expect(onURLChange).toHaveBeenLastCalledWith(
				'https://example.com/photo.jpg',
				true
			);
		});
	});

	describe('image preview', () => {
		it('does not show a preview when url is empty', () => {
			render(<URLSelector onURLChange={jest.fn()} url="" />);

			expect(screen.queryByRole('img')).not.toBeInTheDocument();
		});

		it('does not show a preview when url is invalid', () => {
			render(<URLSelector onURLChange={jest.fn()} url="not-a-url" />);

			expect(screen.queryByRole('img')).not.toBeInTheDocument();
		});

		it('shows a preview image when url is valid', () => {
			render(
				<URLSelector
					onURLChange={jest.fn()}
					url="https://example.com/photo.jpg"
				/>
			);

			expect(screen.getByRole('img')).toHaveAttribute(
				'src',
				'https://example.com/photo.jpg'
			);
		});

		it('shows an error message when the image fails to load', () => {
			render(
				<URLSelector
					onURLChange={jest.fn()}
					url="https://example.com/photo.jpg"
				/>
			);

			fireEvent.error(screen.getByRole('img'));

			expect(
				screen.getByText('the-image-could-not-be-loaded')
			).toBeInTheDocument();

			expect(screen.queryByRole('img')).not.toBeInTheDocument();
		});

		it('resets the image error when the url changes', async () => {
			const {rerender} = render(
				<URLSelector
					onURLChange={jest.fn()}
					url="https://example.com/a.jpg"
				/>
			);

			fireEvent.error(screen.getByRole('img'));

			expect(
				screen.getByText('the-image-could-not-be-loaded')
			).toBeInTheDocument();

			rerender(
				<URLSelector
					onURLChange={jest.fn()}
					url="https://example.com/b.jpg"
				/>
			);

			await waitFor(() => {
				expect(screen.getByRole('img')).toHaveAttribute(
					'src',
					'https://example.com/b.jpg'
				);
			});

			expect(
				screen.queryByText('the-image-could-not-be-loaded')
			).not.toBeInTheDocument();
		});
	});
});
