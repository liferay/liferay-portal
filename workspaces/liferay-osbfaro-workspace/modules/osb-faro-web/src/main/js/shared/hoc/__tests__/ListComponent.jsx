import ListComponent from '../ListComponent';
import React from 'react';
import {render} from '@testing-library/react';

describe('ListComponent', () => {
	it('renders', () => {
		const {container} = render(
			<ListComponent items={[]} total={0} />
		);

		expect(container).toMatchSnapshot();
	});
});
