import DynamicSegmentEdit from '../Dynamic';
import React from 'react';
import {cleanup, render} from 'test/render';
import {List} from 'immutable';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('contacts/hoc/segment/WithBaseEdit', () => Component => Component);
jest.mock(
	'segment/segment-editor/dynamic/hoc/WithPropertyGroups',
	() => Component => Component
);

// Capture the segment type the editor is rendered with.

jest.mock('segment/segment-editor/dynamic', () => ({
	__esModule: true,
	default: ({type}) => <div data-testid='segment-type'>{type}</div>
}));

const renderEdit = ({params = {}, segment} = {}) =>
	render(
		<WorkspacePage params={params}>
			<DynamicSegmentEdit
				groupId='23'
				id='123'
				propertyGroupsIList={new List()}
				segment={segment}
			/>
		</WorkspacePage>
	);

describe('DynamicSegmentEdit', () => {
	afterEach(cleanup);

	it("should use an existing segment's type", () => {
		const {getByTestId} = renderEdit({
			segment: {segmentType: 'REAL_TIME'}
		});

		expect(getByTestId('segment-type').textContent).toBe('REAL_TIME');
	});

	it('should use the type query param when there is no existing segment', () => {
		const {getByTestId} = renderEdit({params: {type: 'REAL_TIME'}});

		expect(getByTestId('segment-type').textContent).toBe('REAL_TIME');
	});

	it('should default to BATCH when neither a segment nor a type param is present', () => {
		const {getByTestId} = renderEdit({});

		expect(getByTestId('segment-type').textContent).toBe('BATCH');
	});
});
