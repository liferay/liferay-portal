jest.unmock('shared/components/DocumentTitle');

import React from 'react';
import {render} from '@testing-library/react';
import {User} from 'shared/util/records';
import {WorkspacesBasePage} from '../BasePage';
import {mockPageConfig, WorkspacePage} from 'test/mock-page-context';

const currentUser = new User({
	emailAddress: 'test@test.com',
	name: 'Test Test'
});

const DefaultComponent = props => (
	<WorkspacesBasePage
		pageConfig={mockPageConfig()}
		currentUser={currentUser}
		title='Test Title'
		{...props}
	/>
);

describe('WorkspacesBasePage', () => {
	it('should render', () => {
		const {container} = render(
			<WorkspacePage><DefaultComponent
				details={[
					<p key='1'>{'Test Details'}</p>,
					<p key='2'>{'More Test Details'}</p>
				]}
			/></WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});

	it('should render when details is jsx', () => {
		const {getByText} = render(
			<WorkspacePage><DefaultComponent details={<b>{'Test0'}</b>} /></WorkspacePage>
		);

		expect(getByText('Test0')).toBeInTheDocument();
	});

	it('should render when details is a string', () => {
		const {getByText} = render(
			<WorkspacePage><DefaultComponent details='Test Details' /></WorkspacePage>
		);

		expect(getByText('Test Details')).toBeInTheDocument();
	});

	it('should hide the logo container while the LDP plan check is loading', () => {
		const {container} = render(<WorkspacePage><DefaultComponent loadingLDPEnabled /></WorkspacePage>);

		expect(
			container.querySelector('.logo-container').className
		).toContain('loading');
	});

	it('should show the logo container once the LDP plan check resolves', () => {
		const {container} = render(<WorkspacePage><DefaultComponent /></WorkspacePage>);

		expect(
			container.querySelector('.logo-container').className
		).not.toContain('loading');
	});

	it('should append Analytics Cloud to the document title when ldpEnabled is false', () => {
		render(<WorkspacePage><DefaultComponent /></WorkspacePage>);

		expect(document.title).toEqual('Test Title - Analytics Cloud');
	});

	it('should append Liferay Data Platform to the document title when ldpEnabled is true', () => {
		render(<WorkspacePage><DefaultComponent ldpEnabled /></WorkspacePage>);

		expect(document.title).toEqual('Test Title - Liferay Data Platform');
	});

	it('should render with back button', () => {
		const {getByText} = render(
			<WorkspacePage><DefaultComponent
				backLabel='Back to Test'
				backURL='#'
				details={['Test Details. ', 'More Test Details']}
			/></WorkspacePage>
		);

		expect(getByText('Back to Test')).toBeInTheDocument();
	});
});
