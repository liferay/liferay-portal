import ConnectorEntities from '../ConnectorEntities';
import React from 'react';
import {ConnectorStatus, Entity} from '../types';
import {render} from '@testing-library/react';

describe('ConnectorEntities', () => {
	it('renders one item per entity with its derived label', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}, {entity: Entity.Events}]}
				syncedCounts={{}}
			/>
		);

		expect(getByText(/^accounts$/i)).toBeInTheDocument();
		expect(getByText(/^events$/i)).toBeInTheDocument();
	});

	it('renders the synced count when it is a non-negative number', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 42}}
			/>
		);

		expect(getByText(/42/)).toBeInTheDocument();
	});

	it('renders the synced count with comma separators when it is large', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 279089}}
			/>
		);

		expect(getByText('279,089 Items Synced')).toBeInTheDocument();
	});

	it('renders the synced count when it is zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 0}}
			/>
		);

		expect(getByText(/0/)).toBeInTheDocument();
	});

	it('hides the synced count when no value is provided', () => {
		const {queryByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{}}
			/>
		);

		expect(queryByText(/items synced/i)).toBeNull();
	});

	it('renders the Configured label with success display when count is greater than zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 5}}
			/>
		);

		expect(getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('renders the Unconfigured label when count is zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 0}}
			/>
		);

		expect(getByText(/^unconfigured$/i)).toBeInTheDocument();
	});

	it('renders the Unconfigured label when no count is provided', () => {
		const {getByText} = render(
			<ConnectorEntities
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{}}
			/>
		);

		expect(getByText(/^unconfigured$/i)).toBeInTheDocument();
	});

	it('renders the Unconfigured label when connector status is Disconnected even with count greater than zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Disconnected}
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 5}}
			/>
		);

		expect(getByText(/^unconfigured$/i)).toBeInTheDocument();
	});

	it('renders the Configured label when connector status is Active and count is greater than zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Active}
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 5}}
			/>
		);

		expect(getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('renders the Configured label when connector status is Inactive and count is greater than zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Inactive}
				entities={[{entity: Entity.Accounts}]}
				syncedCounts={{[Entity.Accounts]: 5}}
			/>
		);

		expect(getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('renders nothing inside the list when no entities are provided', () => {
		const {container} = render(
			<ConnectorEntities entities={[]} syncedCounts={{}} />
		);

		expect(container.querySelectorAll('.list-group-item')).toHaveLength(0);
	});

	it('renders every labelled count on one line and Configured when any is greater than zero', () => {
		const {getByText} = render(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Active}
				entities={[{entity: Entity.Accounts, fetchCounts: jest.fn()}]}
				labelledCounts={{
					[Entity.Accounts]: [
						{label: '1,248 Items Synced', value: 1248},
						{label: '1,102 Items Matched', value: 1102},
						{label: '0 Accounts Enriched', value: 0},
					],
				}}
				syncedCounts={{}}
			/>
		);

		expect(
			getByText(
				/^1,248 items synced \| 1,102 items matched \| 0 accounts enriched$/i
			)
		).toBeInTheDocument();
		expect(getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('renders Active when connected and Inactive when disconnected with showActiveEntityStatus', () => {
		const {getByText, rerender} = render(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Active}
				entities={[{entity: Entity.Accounts}]}
				showActiveEntityStatus
				syncedCounts={{[Entity.Accounts]: 0}}
			/>
		);

		expect(getByText(/^active$/i)).toBeInTheDocument();

		rerender(
			<ConnectorEntities
				connectorStatus={ConnectorStatus.Disconnected}
				entities={[{entity: Entity.Accounts}]}
				showActiveEntityStatus
				syncedCounts={{[Entity.Accounts]: 5}}
			/>
		);

		expect(getByText(/^inactive$/i)).toBeInTheDocument();
	});
});
