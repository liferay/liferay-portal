import client from 'shared/apollo/client';
import CriteriaRow from '../CriteriaRow';
import mockStore from 'test/mock-store';
import React from 'react';
import {ApolloProvider} from '@apollo/client';
import {CAMPAIGN_PROPERTY} from '../../utils/properties';
import {cleanup, fireEvent, render, screen} from '@testing-library/react';
import {DndProvider} from 'react-dnd';
import {fromJS, List, Map} from 'immutable';
import {getDefaultValue} from '../../criteria-sidebar/CriteriaSidebarCollapse';
import {HTML5Backend} from 'react-dnd-html5-backend';
import {MockedProvider} from '@apollo/client/testing';
import {mockPreferenceReq} from 'test/graphql-data';
import {Provider} from 'react-redux';
import {ReferencedObjectsContext} from '../../context/referencedObjects';

const WrapperComponent = ({children}) => (
	<ApolloProvider client={client}>
		<Provider store={mockStore()}>
			<MockedProvider mocks={[mockPreferenceReq()]}>
				{children}
			</MockedProvider>
		</Provider>
	</ApolloProvider>
);

const CampaignRow = ({campaignId, onDelete = jest.fn()}) => (
	<WrapperComponent>
		<ReferencedObjectsContext.Provider
			value={{
				referencedEntities: fromJS({
					campaigns: {c1: {campaignName: 'Spring Sale', id: 'c1'}}
				}),
				referencedProperties: Map()
			}}
		>
			<DndProvider backend={HTML5Backend}>
				<CriteriaRow
					criterion={{
						operatorName: 'campaigns-filter',
						propertyName: 'id',
						rowId: 'row_0',
						touched: false,
						valid: true,
						value: getDefaultValue(CAMPAIGN_PROPERTY).setIn(
							['criterionGroup', 'items', 0, 'value'],
							List([campaignId])
						)
					}}
					index={0}
					onDelete={onDelete}
				/>
			</DndProvider>
		</ReferencedObjectsContext.Provider>
	</WrapperComponent>
);

describe('CriteriaRow', () => {
	afterEach(cleanup);

	it('should render', () => {
		const {getAllByText, getByText} = render(
			<WrapperComponent>
				<DndProvider backend={HTML5Backend}>
					<CriteriaRow
						criterion={{
							operatorName: 'sessions-filter',
							propertyName: 'context/referrer',
							rowId: 'row_0',
							touched: false,
							valid: true,
							value: fromJS({
								criterionGroup: {
									conjunctionName: 'and',
									criteriaGroupId: 'group_0',
									items: [
										{
											operatorName: 'ne',
											propertyName: 'context/referrer',
											rowId: 'row_1',
											touched: false,
											valid: true
										},
										{
											operatorName: 'gt',
											propertyName: 'completeDate',
											rowId: 'row_2',
											touched: false,
											valid: true
										}
									]
								}
							})
						}}
						referencedAssetsIMap={new Map()}
						referencedPropertiesIMap={new Map()}
					/>
				</DndProvider>
			</WrapperComponent>
		);

		fireEvent.click(getByText('is not'));

		expect(getByText('is')).toBeInTheDocument();
		expect(getAllByText('is not')[1]).toBeInTheDocument();
		expect(getByText('contains')).toBeInTheDocument();
		expect(getByText('does not contain')).toBeInTheDocument();
		expect(getByText('is known')).toBeInTheDocument();
		expect(getByText('is unknown')).toBeInTheDocument();
	});

	it('should name the row with its attribute, operator and value, and its operator picker', () => {
		const {getByRole} = render(
			<WrapperComponent>
				<DndProvider backend={HTML5Backend}>
					<CriteriaRow
						criterion={{
							operatorName: 'eq',
							propertyName: 'knownSinceDate',
							rowId: 'row_0',
							touched: false,
							valid: true,
							value: '2026-01-15'
						}}
						referencedAssetsIMap={new Map()}
						referencedPropertiesIMap={new Map()}
					/>
				</DndProvider>
			</WrapperComponent>
		);

		expect(
			getByRole('listitem', {name: /known since date.*2026/i})
		).toBeInTheDocument();
		expect(getByRole('combobox', {name: /^operator$/i})).toBeInTheDocument();
		expect(getByRole('button', {name: /^menu$/i})).toBeInTheDocument();
	});

	describe('row focus', () => {
		const Rows = ({sequential, values}) => (
			<WrapperComponent>
				<DndProvider backend={HTML5Backend}>
					{values.map((value, index) => (
						<CriteriaRow
							criterion={{
								operatorName: 'eq',
								propertyName: 'knownSinceDate',
								rowId: `row_${index}`,
								touched: false,
								valid: true,
								value
							}}
							index={index}
							key={value}
							referencedAssetsIMap={new Map()}
							referencedPropertiesIMap={new Map()}
							sequential={sequential}
						/>
					))}
				</DndProvider>
			</WrapperComponent>
		);

		it('should receive focus as a single row', () => {
			const {getByRole} = render(<Rows values={['2026-01-15']} />);

			const row = getByRole('listitem', {name: /known since date.*2026/i});

			row.focus();

			expect(row).toHaveAttribute('tabindex', '0');
			expect(row).toHaveFocus();
		});

		it('should tell apart two rows with the same attribute', () => {
			const {getAllByRole} = render(
				<Rows values={['2026-01-15', '2026-03-20']} />
			);

			const rows = getAllByRole('listitem', {name: /known since date/i});

			expect(rows).toHaveLength(2);
			expect(rows[0]).toHaveAccessibleName(/2026-01-15|01\/15\/2026/);
			expect(rows[1]).toHaveAccessibleName(/2026-03-20|03\/20\/2026/);
		});

		it('should start the name with the conjunction that precedes the row', () => {
			const {getByRole} = render(
				<WrapperComponent>
					<DndProvider backend={HTML5Backend}>
						<CriteriaRow
							criterion={{
								operatorName: 'eq',
								propertyName: 'knownSinceDate',
								rowId: 'row_0',
								touched: false,
								valid: true,
								value: '2026-01-15'
							}}
							precedingConjunction='And'
							referencedAssetsIMap={new Map()}
							referencedPropertiesIMap={new Map()}
						/>
					</DndProvider>
				</WrapperComponent>
			);

			expect(
				getByRole('listitem', {name: /^and .*known since date.*2026/i})
			).toBeInTheDocument();
		});

		it('should name a sequential row as a group that takes the focus', () => {
			const {getByRole} = render(
				<Rows sequential values={['2026-01-15']} />
			);

			const row = getByRole('group', {name: /known since date.*2026/i});

			expect(row).toHaveAttribute('tabindex', '0');
		});
	});

	it('should render w/ Non-Existent Property message and only the delete action', () => {
		const onDelete = jest.fn();

		const {getByRole, queryByRole} = render(
			<WrapperComponent>
				<DndProvider backend={HTML5Backend}>
					<CriteriaRow
						index={3}
						onDelete={onDelete}
						referencedAssetsIMap={new Map()}
						referencedPropertiesIMap={new Map()}
					/>
				</DndProvider>
			</WrapperComponent>
		);

		expect(getByRole('alert')).toHaveTextContent(
			/^attribute no longer exists\.$/i
		);
		expect(queryByRole('button', {name: /^menu$/i})).not.toBeInTheDocument();

		fireEvent.click(getByRole('button', {name: /^delete$/i}));

		expect(onDelete).toHaveBeenCalledWith(3);
	});

	it('should not flag a campaign that still exists', () => {
		render(<CampaignRow campaignId="c1" />);

		expect(
			screen.queryByText(/campaign no longer exists/i)
		).not.toBeInTheDocument();
	});

	it('should only offer to remove a campaign that no longer exists', () => {
		const onDelete = jest.fn();

		render(<CampaignRow campaignId="deleted" onDelete={onDelete} />);

		expect(screen.getByRole('alert')).toHaveTextContent(
			/^campaign no longer exists\.$/i
		);
		expect(
			screen.queryByRole('button', {name: /^menu$/i})
		).not.toBeInTheDocument();

		fireEvent.click(screen.getByRole('button', {name: /^delete$/i}));

		expect(onDelete).toHaveBeenCalledWith(0);
	});
});
