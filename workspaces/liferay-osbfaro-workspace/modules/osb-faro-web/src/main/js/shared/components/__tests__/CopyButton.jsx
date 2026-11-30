import CopyButton from '../CopyButton';
import React from 'react';
import StopClickPropagation from 'shared/components/table/cell-components/StopClickPropagation';
import {cleanup, fireEvent, render} from '@testing-library/react';

const getToastMessages = () =>
	Liferay.Util.openToast.mock.calls.map(([{message}]) => message);

describe('CopyButton', () => {
	afterEach(() => {
		cleanup();

		jest.clearAllMocks();
	});

	it('should render', () => {
		const {container} = render(
			<CopyButton displayType='secondary' text='foo' />
		);

		expect(container).toMatchSnapshot();
	});

	it('should copy the text when an ancestor stops the click propagation', () => {
		document.execCommand = jest.fn(() => true);

		const {getByRole} = render(
			<StopClickPropagation>
				<CopyButton displayType='secondary' text='foo' />
			</StopClickPropagation>
		);

		fireEvent.click(getByRole('button'));

		expect(document.execCommand).toHaveBeenCalledWith('copy');
	});

	it('announces a copy that succeeded', () => {
		document.execCommand = jest.fn(() => true);

		const {getByRole} = render(
			<CopyButton displayType='secondary' text='foo' />
		);

		fireEvent.click(getByRole('button'));

		expect(getToastMessages()).toContain(
			'Copied successfully to the clipboard.'
		);
	});

	it('says nothing when the copy failed', () => {
		document.execCommand = jest.fn(() => false);

		const {getByRole} = render(
			<CopyButton displayType='secondary' text='foo' />
		);

		fireEvent.click(getByRole('button'));

		expect(getToastMessages()).toEqual([]);
	});
});
