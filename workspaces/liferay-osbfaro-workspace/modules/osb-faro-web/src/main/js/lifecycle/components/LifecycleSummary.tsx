import BaseEditPage from 'shared/components/base-edit-page';
import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import React from 'react';
import {ClayInput} from '@clayui/form';
import {formatDateToTimeZone} from 'shared/util/date';
import {getFieldErrorMessage} from 'lifecycle/utils/lifecycleValidation';
import {getStageCountLabel} from 'lifecycle/utils/lifecycleLabels';
import {
	LIFECYCLE_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';
import {
	getOverviewMetricSlotName,
	OverviewMetricSlot,
} from 'lifecycle/utils/overviewMetrics';
import {noop} from 'lodash';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {sub} from 'shared/util/lang';
import {useTimeZone} from 'shared/hooks/useTimeZone';

interface ILifecycleSummaryProps {
	authorName: string;
	description: string;
	isFieldErrorVisible?: (id: string) => boolean;
	modifiedDate?: number | null;
	name: string;
	nameTaken?: boolean;
	onDescriptionChange: (description: string) => void;
	onFieldBlur?: (id: string) => void;
	onNameChange: (name: string) => void;
	onUpdateOverviewMetrics: () => void;
	overviewMetrics: OverviewMetricSlots<OverviewMetricSlot>;
	stageCount: number;
}

const LifecycleSummary: React.FC<ILifecycleSummaryProps> = ({
	authorName,
	description,
	isFieldErrorVisible = () => false,
	modifiedDate,
	name,
	nameTaken = false,
	onDescriptionChange,
	onFieldBlur = noop,
	onNameChange,
	onUpdateOverviewMetrics,
	overviewMetrics,
	stageCount,
}) => {
	const {timeZoneId} = useTimeZone();

	const descriptionErrorMessage = getFieldErrorMessage({
		maxLength: LIFECYCLE_DESCRIPTION_MAX_LENGTH,
		requiredMessage: Liferay.Language.get(
			'the-description-field-is-required'
		),
		showErrors: isFieldErrorVisible('lifecycleDescription'),
		value: description,
	});

	const nameErrorMessage = getFieldErrorMessage({
		maxLength: LIFECYCLE_NAME_MAX_LENGTH,
		requiredMessage: Liferay.Language.get('the-name-field-is-required'),
		showErrors: isFieldErrorVisible('lifecycleName'),
		takenMessage: nameTaken
			? Liferay.Language.get('enter-a-unique-name')
			: undefined,
		value: name,
	});

	return (
		<>
			<div className="mb-5">
				<BaseEditPage.Title
					errorMessage={nameErrorMessage}
					id="lifecycleName"
					label={Liferay.Language.get('name')}
					maxLength={LIFECYCLE_NAME_MAX_LENGTH}
					onBlur={() => onFieldBlur('lifecycleName')}
					onChange={(event) => onNameChange(event.target.value)}
					placeholder={Liferay.Language.get('new-lifecycle')}
					required
					value={name}
				/>
			</div>

			<LifecycleFieldRow
				errorMessage={descriptionErrorMessage}
				icon="align-left"
				id="lifecycleDescription"
				label={Liferay.Language.get('description')}
				required
			>
				<ClayInput
					aria-describedby={
						descriptionErrorMessage
							? 'lifecycleDescriptionError'
							: undefined
					}
					id="lifecycleDescription"
					maxLength={LIFECYCLE_DESCRIPTION_MAX_LENGTH}
					onBlur={() => onFieldBlur('lifecycleDescription')}
					onChange={(event) =>
						onDescriptionChange(event.target.value)
					}
					required
					value={description}
				/>
			</LifecycleFieldRow>

			<LifecycleFieldRow
				icon="check-circle"
				id="lifecycleStages"
				label={Liferay.Language.get('stages')}
				narrow
			>
				<ClayInput
					className="bg-white"
					id="lifecycleStages"
					readOnly
					value={getStageCountLabel(stageCount)}
				/>
			</LifecycleFieldRow>

			<LifecycleFieldRow
				icon="polls"
				id="lifecycleOverviewMetric0"
				label={Liferay.Language.get('overview-metrics')}
				narrow
			>
				{overviewMetrics.map((metric, index) => (
					<ClayInput
						aria-label={
							sub(Liferay.Language.get('metric-card-x'), [
								index + 1,
							]) as string
						}
						className="bg-white mb-2"
						id={`lifecycleOverviewMetric${index}`}
						key={index}
						readOnly
						value={getOverviewMetricSlotName(metric)}
					/>
				))}

				<ClayButton
					displayType="secondary"
					onClick={onUpdateOverviewMetrics}
					size="sm"
				>
					<ClayIcon className="mr-2" symbol="change" />

					{Liferay.Language.get('update-metrics')}
				</ClayButton>
			</LifecycleFieldRow>

			<LifecycleFieldRow
				icon="user"
				id="lifecycleAuthor"
				label={Liferay.Language.get('last-modified-by')}
				narrow
			>
				<ClayInput
					className="bg-white"
					id="lifecycleAuthor"
					readOnly
					value={authorName}
				/>
			</LifecycleFieldRow>

			<LifecycleFieldRow
				icon="calendar"
				id="lifecycleModifiedDate"
				label={Liferay.Language.get('modified-date')}
				narrow
			>
				<ClayInput
					className="bg-white"
					id="lifecycleModifiedDate"
					readOnly
					value={
						modifiedDate
							? formatDateToTimeZone(
									modifiedDate,
									undefined,
									timeZoneId
								)
							: ''
					}
				/>
			</LifecycleFieldRow>
		</>
	);
};

export default LifecycleSummary;
