import React from 'react';
import Toolbar from '../Toolbar';
import {fireEvent, render, screen} from '@testing-library/react';

const renderToolbar = (children?: React.ReactNode) =>
	render(
		<Toolbar backURL="/back" title="New Event Analysis">
			{children}
		</Toolbar>
	);

describe('BaseEditPage.Toolbar', () => {
	it('renders a back link to the given URL', () => {
		renderToolbar();

		expect(screen.getByRole('link', {name: /back/i})).toHaveAttribute(
			'href',
			'/back'
		);
	});

	it('calls onBack from a back button instead of linking away', () => {
		const onBack = jest.fn();

		render(<Toolbar onBack={onBack} title="Title" />);

		expect(
			screen.queryByRole('link', {name: /back/i})
		).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: /back/i}));

		expect(onBack).toHaveBeenCalledTimes(1);
	});

	it('renders the title as the page heading', () => {
		renderToolbar();

		expect(
			screen.getByRole('heading', {
				level: 1,
				name: /^new event analysis$/i,
			})
		).toBeInTheDocument();
	});

	it('renders the composed children', () => {
		renderToolbar(
			<>
				<Toolbar.Item>
					<span>{'Download Report'}</span>
				</Toolbar.Item>

				<Toolbar.Divider />
			</>
		);

		expect(screen.getByText('Download Report')).toBeInTheDocument();
		expect(screen.getByTestId('toolbar-divider')).toBeInTheDocument();
	});

	it('groups the actions so they wrap together below the title', () => {
		renderToolbar(
			<>
				<Toolbar.Cancel href="/list" />

				<Toolbar.Save label="Save" />
			</>
		);

		const actions = screen.getByTestId('toolbar-actions');

		expect(actions).toContainElement(
			screen.getByRole('link', {name: /cancel/i})
		);
		expect(actions).toContainElement(
			screen.getByRole('button', {name: /^save$/i})
		);
		expect(actions).not.toContainElement(
			screen.getByRole('heading', {level: 1})
		);
	});

	it('renders Cancel as a link to the given URL', () => {
		renderToolbar(<Toolbar.Cancel href="/list" />);

		expect(screen.getByRole('link', {name: /cancel/i})).toHaveAttribute(
			'href',
			'/list'
		);
	});

	it('renders Cancel as a button that calls onClick', () => {
		const onClick = jest.fn();

		renderToolbar(<Toolbar.Cancel onClick={onClick} />);

		expect(
			screen.queryByRole('link', {name: /cancel/i})
		).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: /cancel/i}));

		expect(onClick).toHaveBeenCalledTimes(1);
	});

	it('renders Save as a submit button when asked', () => {
		renderToolbar(<Toolbar.Save label="Save Analysis" type="submit" />);

		expect(
			screen.getByRole('button', {name: /^save analysis$/i})
		).toHaveAttribute('type', 'submit');
	});

	it('submits the form Save names even when the toolbar is outside it', () => {
		const onSubmit = jest.fn((event) => event.preventDefault());

		render(
			<>
				<Toolbar backURL="/back" title="Title">
					<Toolbar.Save
						form="analysisForm"
						label="Save Analysis"
						type="submit"
					/>
				</Toolbar>

				<form id="analysisForm" onSubmit={onSubmit} />
			</>
		);

		fireEvent.click(screen.getByRole('button', {name: /^save analysis$/i}));

		expect(onSubmit).toHaveBeenCalledTimes(1);
	});

	it('disables Save and calls onClick only when enabled', () => {
		const onClick = jest.fn();

		const {rerender} = render(
			<Toolbar backURL="/back" title="Title">
				<Toolbar.Save disabled label="Save" onClick={onClick} />
			</Toolbar>
		);

		expect(screen.getByRole('button', {name: /^save$/i})).toBeDisabled();

		rerender(
			<Toolbar backURL="/back" title="Title">
				<Toolbar.Save label="Save" onClick={onClick} />
			</Toolbar>
		);

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		expect(onClick).toHaveBeenCalledTimes(1);
	});
});
