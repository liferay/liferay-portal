import BasicSettings from './BasicSettings';
import Card from 'shared/components/Card';
import Form from 'shared/components/form';
import FormNavigation from 'settings/components/FormNavigation';
import Interactions from './Interactions';
import Items from './Items';
import NavigationWarning from 'shared/components/NavigationWarning';
import ProgressTimeline from 'shared/components/ProgressTimeline';
import React, {useState} from 'react';
import Summary from './Summary';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {Filter, Job, JobParameter} from '../../utils/utils';
import {
	JobRunDataPeriods,
	JobRunFrequencies,
	JobTypes,
} from 'shared/util/constants';
import {
	RECOMMENDATION_MUTATION,
	RECOMMENDATION_UPDATE_MUTATION,
} from '../../queries/RecommendationMutation';
import {Router} from 'shared/types';
import {Routes, toRoute} from 'shared/util/router';
import {sub} from 'shared/util/lang';
import {useMutation} from '@apollo/client';
import {withHistory} from 'shared/hoc';

const STEPS: {component: React.ComponentType<any>; title: string}[] = [
	{
		component: BasicSettings,
		title: Liferay.Language.get('basic-settings'),
	},
	{
		component: Interactions,
		title: Liferay.Language.get('interactions'),
	},
	{
		component: Items,
		title: Liferay.Language.get('items'),
	},
	{
		component: Summary,
		title: Liferay.Language.get('summary'),
	},
];

interface IRecommendationStepCardProps {
	cancelHref: string;
	history: {
		push: (value: string) => void;
	};
	job?: Job;
	jobType?: JobTypes;
	router: Router;
}

const RecommendationStepCard: React.FC<IRecommendationStepCardProps> = ({
	cancelHref,
	history,
	job,
	jobType,
	router,
}) => {
	const {
		params: {groupId},
	} = router;

	const [currentStep, setCurrentStep] = useState(0);
	const [disabled, setDisabled] = useState(true);

	const [createRecommendationJob] = useMutation(RECOMMENDATION_MUTATION);
	const [updateRecommendationJob] = useMutation(
		RECOMMENDATION_UPDATE_MUTATION
	);

	const handleNext = (event: React.MouseEvent) => {
		event.preventDefault();

		setCurrentStep(currentStep + 1);
	};

	const handleSubmit = (
		{
			includePreviousPeriod,
			itemFilters,
			name,
			runDataPeriod,
			runFrequency,
			runNow,
			type,
		}: {
			includePreviousPeriod: string | boolean;
			itemFilters: Filter[];
			name: string;
			runDataPeriod: JobRunDataPeriods;
			runFrequency: JobRunFrequencies;
			runNow: boolean;
			type: JobTypes;
		},
		{setSubmitting}: {setSubmitting: (value: boolean) => void}
	) => {
		let parameters = [
			{
				name: 'includePreviousPeriod',
				value: includePreviousPeriod,
			},
		];

		if (itemFilters.length) {
			parameters = [
				{
					name: 'includePreviousPeriod',
					value: includePreviousPeriod,
				},
				...itemFilters.map(
					({name, value}: {name: string; value: string}) => ({
						name,
						value,
					})
				),
			];
		}

		const mutationFn = job
			? () =>
					updateRecommendationJob({
						variables: {
							jobId: job.id,
							name,
							parameters,
							runDataPeriod,
							runFrequency,
							runNow,
						},
					})
			: () =>
					createRecommendationJob({
						variables: {
							name,
							parameters,
							runDataPeriod,
							runFrequency,
							runNow,
							type,
						},
					});

		const key = job ? 'updateJob' : 'createJob';

		mutationFn()
			.then(
				({
					data: {
						[key]: {name},
					},
				}) => {
					addAlert({
						alertType: Alert.Types.Success,
						message: sub(
							Liferay.Language.get(
								'x-recommendation-model-has-been-saved'
							),
							[name]
						) as string,
					});

					history.push(
						toRoute(Routes.SETTINGS_RECOMMENDATIONS, {
							groupId,
						})
					);
				}
			)
			.catch(() => {
				addAlert({
					alertType: Alert.Types.Error,
					message: Liferay.Language.get(
						'there-was-an-error-processing-your-request.-please-try-again'
					),
				});

				setSubmitting(false);
			});
	};

	const getInitialValues = () => {
		if (job) {
			const {id, name, parameters, runDataPeriod, runFrequency, type} =
				job;

			const includePreviousPeriodParameter: JobParameter | undefined =
				parameters.find(
					({name}: JobParameter) => name === 'includePreviousPeriod'
				);

			const itemFilters: Filter[] = parameters.reduce(
				(acc: Filter[], {name, value}: JobParameter) => {
					if (name === 'includePreviousPeriod') {
						return acc;
					}

					return [...acc, {id: `${name} - ${value}`, name, value}];
				},
				[] as Filter[]
			);

			return {
				id,
				includePreviousPeriod:
					includePreviousPeriodParameter &&
					includePreviousPeriodParameter.value,
				itemFilters,
				name,
				runDataPeriod,
				runFrequency,
				runNow: true,
				type,
			};
		}

		return {
			id: null,
			includePreviousPeriod: false,
			itemFilters: [],
			name: '',
			runDataPeriod: JobRunDataPeriods.Last30Days,
			runFrequency: JobRunFrequencies.Every7Days,
			runNow: true,
			type: jobType,
		};
	};

	const getSubmitMessage = (lastStep: boolean, runNow: boolean): string => {
		if (lastStep) {
			if (runNow) {
				return Liferay.Language.get('save-and-train');
			}

			return Liferay.Language.get('save');
		}

		return Liferay.Language.get('next');
	};

	const StepComponent = STEPS[currentStep].component;

	const lastStep = currentStep === STEPS.length - 1;

	return (
		<Card className="recommendation-step-card-root">
			<Form
				initialValues={getInitialValues() as any}
				onSubmit={handleSubmit}
			>
				{({
					dirty,
					errors,
					handleSubmit,
					initialValues,
					isSubmitting,
					setFieldValue,
					values,
				}) => (
					<Form.Form>
						<NavigationWarning when={dirty && !isSubmitting} />

						<Card.Header>
							<ProgressTimeline
								activeIndex={currentStep}
								items={STEPS}
							/>
						</Card.Header>

						<Card.Body>
							<StepComponent
								currentStep={currentStep}
								disabled={disabled}
								errors={errors}
								groupId={groupId}
								initialValues={initialValues}
								jobRunStatus={job ? job.status : null}
								onSetDisabled={setDisabled}
								runDate={job ? job.runDate : null}
								setFieldValue={setFieldValue}
								setStep={setCurrentStep}
								{...values}
							/>
						</Card.Body>

						<Card.Footer>
							<FormNavigation
								cancelHref={cancelHref}
								enableNext={!disabled}
								onNextStep={
									lastStep ? handleSubmit : handleNext
								}
								onPreviousStep={
									currentStep
										? () => setCurrentStep(currentStep - 1)
										: null
								}
								submitMessage={getSubmitMessage(
									lastStep,
									values.runNow
								)}
								submitting={isSubmitting}
							/>
						</Card.Footer>
					</Form.Form>
				)}
			</Form>
		</Card>
	);
};

export default withHistory(RecommendationStepCard);
