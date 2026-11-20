import EntityList from '../EntityList';
import React from 'react';
import {cleanup, render} from '@testing-library/react';
import {mockIndividual, mockSegment} from 'test/data';
import {WorkspacePage} from 'test/mock-page-context';

const items = [
	mockIndividual(0, {total: 123}),
	mockIndividual(1, {total: 123}),
	mockIndividual(2, {total: 123})
];

const segments = [mockSegment(1, {segmentType: 'BATCH'})];

const WrappedComponent = EntityList;

describe('EntityList', () => {
	afterEach(cleanup);

	it('should render', () => {
		const {container} = render(
			<WorkspacePage><WrappedComponent items={items} /></WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});

	it('should render noItemsContent', () => {
		const noItemsContent = <h1>{'No Items!'}</h1>;
		const {getByText} = render(
			<WorkspacePage><WrappedComponent
				noItemsContent={noItemsContent}
				total={0}
			/></WorkspacePage>
		);

		expect(getByText('No Items!')).toBeInTheDocument();
	});

	it('should render a list of segments with segment icons', () => {
		const {container} = render(
			<WorkspacePage><WrappedComponent header='foo bar' items={segments} /></WorkspacePage>
		);

		expect(
			container.querySelectorAll(
				'.lexicon-icon-individual_dynamic_segment'
			).length
		).toBe(1);
	});
});
