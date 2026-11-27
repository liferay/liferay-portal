import AddPropertyForm from '../AddPropertyForm';
import React from 'react';
import {render} from '@testing-library/react';

describe('DistributionCard AddPropertyForm', () => {
	it('renders', () => {
		const {getByText} = render(<AddPropertyForm />);

		expect(
			getByText(
				Liferay.Language.get('add-a-breakdown-by-individual-attribute')
			)
		).toBeInTheDocument();
		expect(getByText(Liferay.Language.get('save'))).toBeInTheDocument();
	});
});
