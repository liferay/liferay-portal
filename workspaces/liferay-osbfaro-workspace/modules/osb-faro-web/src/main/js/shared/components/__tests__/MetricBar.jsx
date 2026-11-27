import MetricBar from '../MetricBar';
import React from 'react';
import {render} from '@testing-library/react';

describe('MetricBar', () => {
	it('should render', () => {
		const {container} = render(<MetricBar />);
		expect(container).toMatchSnapshot();
	});

	it('should render full MetricBar', () => {
		const {container} = render(<MetricBar percent={1} />);
		expect(container).toMatchSnapshot();
	});

	it('should render small MetricBar', () => {
		const {container} = render(<MetricBar size='sm' />);
		expect(container).toMatchSnapshot();
	});

	it('should render w/ children', () => {
		const {getByText} = render(
			<MetricBar>
				<div data-testid='child'>{'Test Test'}</div>
			</MetricBar>
		);
		expect(getByText('Test Test')).toBeInTheDocument();
	});
});
