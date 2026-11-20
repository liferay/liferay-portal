import React from 'react';
import Welcome from '../Welcome';
import {cleanup, fireEvent, render} from '@testing-library/react';
import {noop} from 'lodash';
import {WorkspacePage} from 'test/mock-page-context';

describe('Welcome', () => {
	afterEach(cleanup);

	it('should render', () => {
		const {container} = render(
			<WorkspacePage>
				<Welcome onClose={noop} onNext={noop} />
			</WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});

	it('should call onNext when "Next" is clicked', () => {
		const spy = jest.fn();

		const {queryByText} = render(
			<WorkspacePage>
				<Welcome onClose={noop} onNext={spy} />
			</WorkspacePage>
		);

		expect(spy).not.toBeCalled();

		fireEvent.click(queryByText(/^next$/i));

		expect(spy).toBeCalled();
	});

	it('names Liferay Data Platform in the upgrade message for an LDP workspace', () => {
		const {queryByText} = render(
			<WorkspacePage ldpEnabled>
				<Welcome onNext={noop} />
			</WorkspacePage>
		);

		expect(
			queryByText(
				/^we have upgraded your liferay data platform workspace to include properties\.$/i
			)
		).toBeTruthy();
	});
});
