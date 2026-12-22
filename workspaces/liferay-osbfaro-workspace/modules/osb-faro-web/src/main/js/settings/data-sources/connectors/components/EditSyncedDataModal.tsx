import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayModal from '@clayui/modal';
import ErrorAlert from './ErrorAlert';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import React, {useState} from 'react';
import SyncedDataFilterValues from './SyncedDataFilterValues';
import SyncedDataTree from './SyncedDataTree';
import {ClayInput} from '@clayui/form';
import {countSelectedItems, filterEntities} from '../utils/syncedDataSelection';
import {getPluralMessage} from 'shared/util/lang';
import {
	SyncedDataEntity,
	SyncedDataFilterValues as SyncedDataFilterValuesType,
	SyncedDataSelection,
} from '../utils/types';

interface IEditSyncedDataModalProps {
	dataSourceId: string;
	entities: SyncedDataEntity[];
	errorMessage?: string;
	groupId: string;
	initialFilterValues: SyncedDataFilterValuesType;
	initialSelection: SyncedDataSelection;
	isSaving?: boolean;
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onCancel: () => void;
	onSelect: (
		selection: SyncedDataSelection,
		filterValues: SyncedDataFilterValuesType
	) => void;
}

export const EditSyncedDataModal: React.FC<IEditSyncedDataModalProps> = ({
	dataSourceId,
	entities,
	errorMessage,
	groupId,
	initialFilterValues,
	initialSelection,
	isSaving = false,
	observer,
	onCancel,
	onSelect,
}) => {
	const [filterValues, setFilterValues] = useState(initialFilterValues);
	const [searchTerm, setSearchTerm] = useState('');
	const [selection, setSelection] = useState(initialSelection);

	const filterableEntities = entities.filter(
		({entityType, filterable}) => filterable && selection[entityType]
	);

	const visibleEntities = filterEntities({entities, searchTerm});

	return (
		<ClayModal observer={observer}>
			<ClayModal.Header>
				{Liferay.Language.get('edit-synced-data')}
			</ClayModal.Header>

			<ClayModal.Body scrollable>
				{errorMessage && <ErrorAlert message={errorMessage} />}

				<p className="text-secondary">
					{Liferay.Language.get(
						'select-the-entities-and-fields-you-would-like-to-sync-to-liferay-data-platform'
					)}
				</p>

				<ClayInput.Group className="mb-3">
					<ClayInput.GroupItem>
						<ClayInput
							aria-label={Liferay.Language.get('search')}
							insetAfter
							onChange={({target}) => setSearchTerm(target.value)}
							placeholder={Liferay.Language.get('search')}
							type="text"
							value={searchTerm}
						/>

						<ClayInput.GroupInsetItem after tag="span">
							<ClayIcon className="mx-2" symbol="search" />
						</ClayInput.GroupInsetItem>
					</ClayInput.GroupItem>
				</ClayInput.Group>

				<div className="align-items-center bg-light border-bottom d-flex mb-3 px-3 py-2">
					<span className="mr-3 text-secondary">
						{getPluralMessage(
							Liferay.Language.get('x-item-selected'),
							Liferay.Language.get('x-items-selected'),
							countSelectedItems(selection)
						)}
					</span>

					<ClayButton
						displayType="link"
						onClick={() => {
							setFilterValues({});
							setSelection({});
						}}
						size="sm"
					>
						{Liferay.Language.get('clear-all')}
					</ClayButton>
				</div>

				{visibleEntities.length ? (
					<SyncedDataTree
						entities={entities}
						isSearching={!!searchTerm.trim()}
						onSelectionChange={setSelection}
						selection={selection}
						visibleEntities={visibleEntities}
					/>
				) : (
					<NoResultsDisplay
						title={Liferay.Language.get('no-results-were-found')}
					/>
				)}

				{filterableEntities.map((entity) => (
					<SyncedDataFilterValues
						dataSourceId={dataSourceId}
						entity={entity}
						groupId={groupId}
						key={entity.entityType}
						onChange={(values) =>
							setFilterValues({
								...filterValues,
								[entity.entityType]: values,
							})
						}
						values={filterValues[entity.entityType] ?? []}
					/>
				))}
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onCancel}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton
							disabled={isSaving}
							onClick={() => onSelect(selection, filterValues)}
						>
							{Liferay.Language.get('select')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
};

export default EditSyncedDataModal;
