import BaseEditPage from 'shared/components/base-edit-page';
import Breadcrumbs from 'shared/components/Breadcrumbs';
import Card from 'shared/components/Card';
import CriteriaBuilder from 'lifecycle/components/CriteriaBuilder';
import ClayPopover from '@clayui/popover';
import Label from '@clayui/label';
import LifecycleFieldRow from 'lifecycle/components/LifecycleFieldRow';
import Panel from '@clayui/panel';
import React from 'react';
import {ClayButtonWithIcon} from '@clayui/button';
import {ClayInput, ClayToggle} from '@clayui/form';
import {ICatalogField} from 'shared/api/catalog';
import {Text} from '@clayui/core';
import {IStageConfig} from 'lifecycle/utils/stageConfiguration';
import {isStageConfigured} from 'lifecycle/utils/lifecycleOperators';
import {getFieldErrorMessage} from 'lifecycle/utils/lifecycleValidation';
import {
	LIFECYCLE_STAGE_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_STAGE_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';
import {noop} from 'lodash';

interface IStageSectionProps {
	children: React.ReactNode;
	description: string;
	title: string;
}

const StageSection: React.FC<IStageSectionProps> = ({
	children,
	description,
	title,
}) => (
	<Panel
		collapsable
		collapseHeaderClassNames="border-bottom px-0"
		defaultExpanded
		displayTitle={
			<Panel.Title>
				<Text color="secondary" size={4} weight="semi-bold">
					{title}
				</Text>
			</Panel.Title>
		}
		displayType="unstyled"
		showCollapseIcon
	>
		<Panel.Body className="px-0">
			<p className="mb-4 text-secondary">{description}</p>

			{children}
		</Panel.Body>
	</Panel>
);

interface IStageConfigurationPanelProps {
	fields?: ICatalogField[];
	isFieldErrorVisible?: (id: string) => boolean;
	lifecycleName: string;
	nameTaken?: boolean;
	onChange: (stageConfig: IStageConfig) => void;
	onFieldBlur?: (id: string) => void;
	onSelectSummary?: () => void;
	stageConfig: IStageConfig;
}

const StageConfigurationPanel: React.FC<IStageConfigurationPanelProps> = ({
	fields = [],
	isFieldErrorVisible = () => false,
	lifecycleName,
	nameTaken = false,
	onChange,
	onFieldBlur = noop,
	onSelectSummary,
	stageConfig,
}) => {
	const nameId = `stageName-${stageConfig.key}`;

	const descriptionId = `stageDescription-${stageConfig.key}`;

	const descriptionErrorMessage = getFieldErrorMessage({
		maxLength: LIFECYCLE_STAGE_DESCRIPTION_MAX_LENGTH,
		requiredMessage: Liferay.Language.get(
			'the-description-field-is-required'
		),
		showErrors: isFieldErrorVisible(descriptionId),
		value: stageConfig.description,
	});

	const nameErrorMessage = getFieldErrorMessage({
		maxLength: LIFECYCLE_STAGE_NAME_MAX_LENGTH,
		requiredMessage: Liferay.Language.get('the-name-field-is-required'),
		showErrors: isFieldErrorVisible(nameId),
		takenMessage: nameTaken
			? Liferay.Language.get('enter-a-unique-name')
			: undefined,
		value: stageConfig.name,
	});

	const configured = isStageConfigured(stageConfig);

	return (
		<>
			<nav aria-label={Liferay.Language.get('breadcrumb')}>
				<Breadcrumbs
					items={[
						{label: lifecycleName},
						{
							active: true,
							label:
								stageConfig.name ||
								Liferay.Language.get('new-stage'),
						},
					]}
					onClick={onSelectSummary}
				/>
			</nav>

			<div className="mb-5">
				<BaseEditPage.Title
					errorMessage={nameErrorMessage}
					id={nameId}
					label={Liferay.Language.get('name')}
					maxLength={LIFECYCLE_STAGE_NAME_MAX_LENGTH}
					onBlur={() => onFieldBlur(nameId)}
					onChange={(event) =>
						onChange({...stageConfig, name: event.target.value})
					}
					placeholder={Liferay.Language.get('new-stage')}
					required
					value={stageConfig.name}
				/>
			</div>

			<LifecycleFieldRow
				errorMessage={descriptionErrorMessage}
				icon="align-left"
				id={descriptionId}
				label={Liferay.Language.get('description')}
				required
			>
				<ClayInput
					aria-describedby={
						descriptionErrorMessage
							? `${descriptionId}Error`
							: undefined
					}
					id={descriptionId}
					maxLength={LIFECYCLE_STAGE_DESCRIPTION_MAX_LENGTH}
					onBlur={() => onFieldBlur(descriptionId)}
					onChange={(event) =>
						onChange({
							...stageConfig,
							description: event.target.value,
						})
					}
					required
					value={stageConfig.description}
				/>
			</LifecycleFieldRow>

			<Card className="mt-4">
				<Card.Body>
					<div className="align-items-center c-gap-2 d-flex mb-4">
						<Text size={6} weight="semi-bold">
							{Liferay.Language.get('stage-conditions')}
						</Text>

						<Label
							displayType={configured ? 'success' : 'secondary'}
							inverse
						>
							{configured
								? Liferay.Language.get('configured')
								: Liferay.Language.get('unconfigured')}
						</Label>
					</div>

					<StageSection
						description={Liferay.Language.get(
							'define-how-accounts-move-between-lifecycle-stages'
						)}
						title={Liferay.Language.get('progression')}
					>
						<div className="align-items-center c-gap-2 d-flex mb-4">
							<ClayToggle
								containerProps={{className: 'mb-0'}}
								label={Liferay.Language.get(
									'enable-max-time-in-stage'
								)}
								onToggle={(maxTimeEnabled) =>
									onChange({...stageConfig, maxTimeEnabled})
								}
								toggled={stageConfig.maxTimeEnabled}
							/>

							<ClayPopover
								alignPosition="top"
								closeOnClickOutside
								header={Liferay.Language.get(
									'max-time-in-stage'
								)}
								trigger={
									<ClayButtonWithIcon
										aria-label={Liferay.Language.get(
											'max-time-in-stage-help'
										)}
										className="text-secondary"
										displayType="unstyled"
										size="xs"
										symbol="question-circle-full"
									/>
								}
							>
								{Liferay.Language.get('max-time-in-stage-help')}
							</ClayPopover>

							<ClayInput
								aria-label={Liferay.Language.get(
									'max-time-in-stage'
								)}
								className="w-auto"
								disabled={!stageConfig.maxTimeEnabled}
								min={1}
								onChange={(
									event: React.ChangeEvent<HTMLInputElement>
								) =>
									onChange({
										...stageConfig,
										maxTimeDays:
											Number(event.target.value) ||
											stageConfig.maxTimeDays,
									})
								}
								sizing="sm"
								type="number"
								value={stageConfig.maxTimeDays}
							/>

							<span className="text-secondary">
								{Liferay.Language.get('days').toLowerCase()}
							</span>
						</div>
					</StageSection>

					<StageSection
						description={Liferay.Language.get(
							'define-entry-triggers-for-each-lifecycle-stage.-an-account-moves-to-a-stage-when-it-meets-the-selected-triggers'
						)}
						title={Liferay.Language.get('triggers')}
					>
						<CriteriaBuilder
							addLabel={Liferay.Language.get('add-trigger')}
							criteria={stageConfig}
							fields={fields}
							matchLabel={Liferay.Language.get(
								'x-of-these-criteria-must-be-met'
							)}
							onChange={({conditions, matchLogic}) =>
								onChange({
									...stageConfig,
									conditions,
									matchLogic,
								})
							}
						/>
					</StageSection>
				</Card.Body>
			</Card>
		</>
	);
};

export default StageConfigurationPanel;
