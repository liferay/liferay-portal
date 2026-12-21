import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import ClayModal from '@clayui/modal';
import NoResultsDisplay from 'shared/components/NoResultsDisplay';
import React, {useState} from 'react';
import SyncedDataTree from './SyncedDataTree';
import {ClayInput} from '@clayui/form';
import {countSelectedItems, filterEntities} from '../utils/syncedDataSelection';
import {getPluralMessage} from 'shared/util/lang';
import {SyncedDataEntity, SyncedDataSelection} from '../utils/types';

interface IEditSyncedDataModalProps {
	entities: SyncedDataEntity[];
	initialSelection: SyncedDataSelection;
	observer: React.ComponentProps<typeof ClayModal>['observer'];
	onCancel: () => void;
	onSelect: (selection: SyncedDataSelection) => void;
}

export const EditSyncedDataModal: React.FC<IEditSyncedDataModalProps> = ({
	entities,
	initialSelection,
	observer,
	onCancel,
	onSelect,
}) => {
	const [searchTerm, setSearchTerm] = useState('');
	const [selection, setSelection] = useState(initialSelection);

	const visibleEntities = filterEntities({entities, searchTerm});

	return (
		<ClayModal observer={observer}>
			<ClayModal.Header>
				{Liferay.Language.get('edit-synced-data')}
			</ClayModal.Header>

			<ClayModal.Body scrollable>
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
						onClick={() => setSelection({})}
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
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton displayType="secondary" onClick={onCancel}>
							{Liferay.Language.get('cancel')}
						</ClayButton>

						<ClayButton onClick={() => onSelect(selection)}>
							{Liferay.Language.get('select')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
};

export default EditSyncedDataModal;
