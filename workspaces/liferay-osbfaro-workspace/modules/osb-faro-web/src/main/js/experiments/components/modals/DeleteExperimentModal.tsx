import BaseModal from 'experiments/components/modals/BaseModal';
import React from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {EXPERIMENT_DELETE_MUTATION} from 'experiments/queries/ExperimentMutation';
import {Observer} from '@clayui/modal/lib/types';
import {useMutation} from '@apollo/client';
import {usePageConfig} from 'shared/context/pageConfig';

interface IDeleteExperimentModalProps {
	experimentId: string;
	observer: Observer;
	onClose: () => void;
}

const DeleteExperimentModal = ({
	experimentId,
	observer,
	onClose,
}: IDeleteExperimentModalProps) => {
	const {testsURL} = usePageConfig();

	const [mutate] = useMutation(EXPERIMENT_DELETE_MUTATION);

	const onSubmit = () =>
		mutate({
			variables: {
				experimentId,
			},
		});

	const onSuccess = () => {
		addAlert({
			alertType: Alert.Types.Success,
			message: Liferay.Language.get('the-test-has-been-deleted'),
		});

		Liferay.Util.navigate(testsURL);
	};

	return (
		<BaseModal
			observer={observer}
			onClose={onClose}
			onSubmit={onSubmit}
			onSuccess={onSuccess}
			status="warning"
			submitMessage={Liferay.Language.get('delete')}
			title={Liferay.Language.get('deleting-test')}
		>
			<p className="font-weight-bold text-secondary">
				{Liferay.Language.get(
					'are-you-sure-you-want-to-delete-this-test'
				)}
			</p>

			<p className="text-secondary">
				{Liferay.Language.get(
					'you-will-permanently-lose-all-test-data-and-results-collected-from-this-test'
				)}{' '}
				{Liferay.Language.get('you-will-not-be-able-to-run-this-test')}{' '}
				{Liferay.Language.get(
					'you-will-not-be-able-to-undo-this-operation'
				)}
			</p>
		</BaseModal>
	);
};

export default DeleteExperimentModal;
