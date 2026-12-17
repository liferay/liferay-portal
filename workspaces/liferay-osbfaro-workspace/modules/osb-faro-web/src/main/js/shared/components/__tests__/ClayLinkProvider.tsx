import ClayLink from '@clayui/link';
import ClayLinkProvider from '../ClayLinkProvider';
import React from 'react';
import {render, screen} from '@testing-library/react';

const LABEL = 'Link label';

const renderLink = (href?: string) =>
	render(
		<ClayLinkProvider>
			<ClayLink className="custom-class" href={href} target="_blank">
				{LABEL}
			</ClayLink>
		</ClayLinkProvider>
	);

describe('ClayLinkProvider', () => {
	it.each([
		'http://www.liferay.com/page',
		'https://www.liferay.com/page?a=b#c',
		'HTTPS://www.liferay.com',
		'/relative/path',
	])('keeps the href, target and rel of %s', (href) => {
		renderLink(href);

		const link = screen.getByText(LABEL);

		expect(link).toHaveAttribute('href', href);
		expect(link).toHaveAttribute('target', '_blank');
		expect(link).toHaveAttribute('rel', 'noreferrer noopener');
	});

	it.each([
		'javascript:alert(1)',
		'JavaScript:alert(1)',
		' javascript:alert(1)',
		'java\tscript:alert(1)',
		'data:text/html,<script>alert(1)</script>',
		'ftp://www.liferay.com',
	])('renders %s without href, target and rel', (href) => {
		renderLink(href);

		const link = screen.getByText(LABEL);

		expect(link.tagName).toBe('A');
		expect(link).not.toHaveAttribute('href');
		expect(link).not.toHaveAttribute('target');
		expect(link).not.toHaveAttribute('rel');
	});

	it('keeps the class names of a rejected link', () => {
		renderLink('javascript:alert(1)');

		expect(screen.getByText(LABEL)).toHaveClass('custom-class');
	});

	it('renders a link without href untouched', () => {
		renderLink();

		const link = screen.getByText(LABEL);

		expect(link).not.toHaveAttribute('href');
		expect(link).toHaveAttribute('target', '_blank');
	});
});
