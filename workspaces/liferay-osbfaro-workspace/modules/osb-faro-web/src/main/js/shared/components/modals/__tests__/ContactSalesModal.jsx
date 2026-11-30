import ContactSalesModal from '../ContactSalesModal';
import React from 'react';
import {cleanup, fireEvent, screen} from '@testing-library/react';
import {noop} from 'lodash';
import {renderModal} from 'test/render-modal';

const DefaultComponent = ({observer, ...props}) => (
	<ContactSalesModal observer={observer} onClose={noop} {...props} />
);

describe('ContactSalesModal', () => {
	afterEach(cleanup);

	it('should render', async () => {
		await renderModal(observer => <DefaultComponent observer={observer} />);

		expect(document.body).toMatchSnapshot();
	});

	it('should render the contact sales title', async () => {
		await renderModal(observer => <DefaultComponent observer={observer} />);

		expect(
			screen.getByRole('heading', {name: /^contact sales$/i})
		).toBeInTheDocument();
	});
});
