import React from 'react';
import StageConfigurationPanel from '../StageConfigurationPanel';
import {
	createStageCondition,
	IStageCondition,
	IStageConfig,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import {LIFECYCLE_STAGE_DEFAULT_MAX_DAYS} from 'lifecycle/utils/constants';
import {ICatalogField} from 'shared/api/catalog';
import {fireEvent, render, screen} from 'test/render';

jest.mock('shared/util/date', () => ({
	...jest.requireActual('shared/util/date'),
	getDateNow: () => jest.requireActual('moment').utc('2026-03-01'),
}));

const baseValue: IStageConfig = {
	conditions: [createStageCondition()],
	description: '',
	id: null,
	key: 'stage-key',
	matchLogic: MatchLogic.All,
	maxTimeDays: LIFECYCLE_STAGE_DEFAULT_MAX_DAYS,
	maxTimeEnabled: true,
	name: 'Aware',
};

const withCondition = (
	condition: Partial<IStageCondition>,
	stage: Partial<IStageConfig> = {}
): IStageConfig => ({
	...baseValue,
	conditions: [{...createStageCondition(), ...condition}],
	...stage,
});

const withConditions = (
	conditions: Partial<IStageCondition>[],
	stage: Partial<IStageConfig> = {}
): IStageConfig => ({
	...baseValue,
	conditions: conditions.map((condition) => ({
		...createStageCondition(),
		...condition,
	})),
	...stage,
});

const textCondition = {
	conditionValue: 'Retail',
	field: 'account.industry',
	fieldDataCategory: 'Text',
	fieldDataType: 'STRING',
	operator: 'is',
};

const mockFields: ICatalogField[] = [
	{
		dataCategory: 'Text',
		dataType: 'STRING',
		description: '',
		displayName: 'Industry',
		id: 'account.industry',
		name: 'account.industry',
		parentField: null,
		tableName: 'account',
	},
	{
		dataCategory: 'Number',
		dataType: 'NUMERIC',
		description: '',
		displayName: 'Annual Revenue',
		id: 'account.annualRevenue',
		name: 'account.annualRevenue',
		parentField: null,
		tableName: 'account',
	},
	{
		dataCategory: 'Boolean',
		dataType: 'BOOLEAN',
		description: '',
		displayName: 'Has Active Pipeline',
		id: 'account.hasActivePipeline',
		name: 'account.hasActivePipeline',
		parentField: null,
		tableName: 'account',
	},
];

const renderPanel = (
	props: Partial<React.ComponentProps<typeof StageConfigurationPanel>> = {}
) =>
	render(
		<StageConfigurationPanel
			fields={mockFields}
			lifecycleName="Growth and Retention Hub"
			onChange={jest.fn()}
			stageConfig={baseValue}
			{...props}
		/>
	);

describe('StageConfigurationPanel', () => {
	it('shows "Unconfigured" until the condition value is selected', () => {
		renderPanel();

		expect(screen.getByText(/^unconfigured$/i)).toBeInTheDocument();
		expect(screen.queryByText(/^configured$/i)).toBeNull();
	});

	it('shows "Configured" once the condition value is selected', () => {
		renderPanel({
			stageConfig: withCondition(
				{
					conditionValue: 'true',
					field: 'HasActivePipeline',
					operator: 'is',
				},
				{description: 'Cold accounts'}
			),
		});

		expect(screen.getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('shows the lifecycle and the stage in the breadcrumb', () => {
		renderPanel();

		const breadcrumb = screen.getByRole('navigation', {
			name: /breadcrumb/i,
		});

		expect(breadcrumb).toHaveTextContent(/growth and retention hub/i);
		expect(breadcrumb).toHaveTextContent(/aware/i);
	});

	it('goes back to the summary from the lifecycle in the breadcrumb', () => {
		const onSelectSummary = jest.fn();

		renderPanel({onSelectSummary});

		fireEvent.click(
			screen.getByRole('button', {name: /growth and retention hub/i})
		);

		expect(onSelectSummary).toHaveBeenCalled();
	});

	it('edits the stage name', () => {
		const onChange = jest.fn();

		renderPanel({onChange});

		const nameInput = screen.getByLabelText(/^name/i);

		expect(nameInput).toHaveValue('Aware');
		expect(nameInput).toHaveAttribute(
			'placeholder',
			expect.stringMatching(/new stage/i)
		);

		fireEvent.change(nameInput, {target: {value: 'Qualified'}});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({name: 'Qualified'})
		);
	});

	it('asks for a unique name once a duplicate name is left', () => {
		renderPanel({isFieldErrorVisible: () => true, nameTaken: true});

		expect(screen.getByText(/enter a unique name/i)).toBeInTheDocument();
	});

	it('shows the required error before the unique name error', () => {
		renderPanel({
			isFieldErrorVisible: () => true,
			nameTaken: true,
			stageConfig: {...baseValue, name: ''},
		});

		expect(
			screen.getByText(/^the name field is required/i)
		).toBeInTheDocument();
		expect(screen.queryByText(/enter a unique name/i)).toBeNull();
	});

	it('stops the stage name at the character limit', () => {
		renderPanel({stageConfig: {...baseValue, name: 'a'.repeat(24)}});

		expect(screen.getByLabelText(/^name/i)).toHaveAttribute(
			'maxLength',
			'24'
		);
		expect(
			screen.getByText(/the character limit has been reached/i)
		).toBeInTheDocument();
	});

	it('stops the stage description at the character limit', () => {
		renderPanel({
			stageConfig: {...baseValue, description: 'a'.repeat(120)},
		});

		expect(screen.getByLabelText(/^description/i)).toHaveAttribute(
			'maxLength',
			'120'
		);
		expect(
			screen.getByText(/the character limit has been reached/i)
		).toBeInTheDocument();
	});

	it('groups the stage conditions into progression and triggers', () => {
		renderPanel();

		expect(screen.getByText(/stage conditions/i)).toBeInTheDocument();
		expect(
			screen.getByText(/define how accounts move/i)
		).toBeInTheDocument();
		expect(screen.getByText(/define entry triggers/i)).toBeInTheDocument();
		expect(
			screen.getByRole('switch', {name: /enable max time in stage/i})
		).toBeInTheDocument();
	});

	it('collapses a section from its header', () => {
		renderPanel();

		const progression = screen.getByRole('button', {name: /progression/i});

		expect(progression).toHaveAttribute('aria-expanded', 'true');

		fireEvent.click(progression);

		expect(progression).toHaveAttribute('aria-expanded', 'false');
	});

	it('renders the stage description input and persists typed text', () => {
		const onChange = jest.fn();

		renderPanel({onChange});

		const descriptionInput = screen.getByLabelText(/^description$/i);

		expect(descriptionInput).toBeInTheDocument();

		fireEvent.change(descriptionInput, {
			target: {value: 'Cold accounts'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({description: 'Cold accounts'})
		);
	});

	it('renders the Account entity label and the field picker', () => {
		renderPanel();

		expect(screen.getByText(/^account$/i)).toBeInTheDocument();
		expect(screen.queryByText('Select Entity')).toBeNull();
		expect(screen.getByText('Select Attribute')).toBeInTheDocument();
		expect(screen.getByRole('spinbutton')).toHaveValue(
			LIFECYCLE_STAGE_DEFAULT_MAX_DAYS
		);
	});

	it('does not cap the max-time value at the default number of days', () => {
		const onChange = jest.fn();

		renderPanel({onChange});

		fireEvent.change(screen.getByRole('spinbutton'), {
			target: {value: '120'},
		});

		expect(onChange).toHaveBeenCalledWith({
			...baseValue,
			maxTimeDays: 120,
		});
	});

	it('does not set an upper limit on the max-time input', () => {
		renderPanel();

		expect(screen.getByRole('spinbutton')).not.toHaveAttribute('max');
	});

	it('renders the selected catalog field display name', () => {
		renderPanel({
			stageConfig: withCondition({field: 'account.annualRevenue'}),
		});

		expect(screen.getByText(/^annual revenue$/i)).toBeInTheDocument();
	});

	it('reveals the next condition picker once the previous is filled', () => {
		renderPanel({stageConfig: withCondition({field: 'account.industry'})});

		expect(screen.getByText('Select Operator')).toBeInTheDocument();
		expect(screen.queryByLabelText(/value/i)).toBeNull();
	});

	it('shows a numeric value input for a number field operator', () => {
		renderPanel({
			stageConfig: withCondition({
				field: 'account.annualRevenue',
				fieldDataCategory: 'Number',
				fieldDataType: 'NUMERIC',
				operator: 'gt',
			}),
		});

		expect(screen.getByText('greater than')).toBeInTheDocument();
		expect(screen.getByLabelText(/value/i)).toHaveAttribute(
			'type',
			'number'
		);
	});

	it('shows a date picker for a date field operator', () => {
		renderPanel({
			stageConfig: withCondition({
				field: 'account.createdDate',
				fieldDataCategory: 'Date',
				fieldDataType: 'DATE',
				operator: 'before',
			}),
		});

		expect(screen.getByText('is before')).toBeInTheDocument();
		expect(
			screen.getByPlaceholderText(/^yyyy-mm-dd$/i)
		).toBeInTheDocument();
		expect(screen.queryByLabelText(/value/i)).toBeNull();
	});

	const dateFieldValue = withCondition({
		field: 'account.createdDate',
		fieldDataCategory: 'Date',
		fieldDataType: 'DATE',
		operator: 'before',
	});

	it('persists a typed date as the condition value', () => {
		const onChange = jest.fn();

		renderPanel({onChange, stageConfig: dateFieldValue});

		fireEvent.change(screen.getByPlaceholderText(/^yyyy-mm-dd$/i), {
			target: {value: '2026-03-15'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({conditionValue: '2026-03-15'}),
				],
			})
		);
	});

	it('persists a picked day as a yyyy-MM-dd condition value', () => {
		const onChange = jest.fn();

		const {container} = renderPanel({
			onChange,
			stageConfig: dateFieldValue,
		});

		fireEvent.click(
			container.querySelector('[data-testid="date-button"]')!
		);

		fireEvent.click(screen.getByText('15'));

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({
						conditionValue:
							expect.stringMatching(/^\d{4}-\d{2}-15$/),
					}),
				],
			})
		);
	});

	it('shows a text value input for a text field operator', () => {
		renderPanel({
			stageConfig: withCondition({
				field: 'account.industry',
				fieldDataCategory: 'Text',
				fieldDataType: 'STRING',
				operator: 'contains',
			}),
		});

		expect(screen.getByText('contains')).toBeInTheDocument();
		expect(screen.getByLabelText(/value/i)).toHaveAttribute('type', 'text');
	});

	it('updates the condition value when the value input changes', () => {
		const onChange = jest.fn();

		renderPanel({
			onChange,
			stageConfig: withCondition({
				field: 'account.annualRevenue',
				fieldDataCategory: 'Number',
				fieldDataType: 'NUMERIC',
				operator: 'gt',
			}),
		});

		fireEvent.change(screen.getByLabelText(/value/i), {
			target: {value: '100'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [expect.objectContaining({conditionValue: '100'})],
			})
		);
	});

	it('suppresses the value input for a boolean field', () => {
		renderPanel({
			stageConfig: withCondition(
				{
					field: 'account.hasActivePipeline',
					fieldDataCategory: 'Boolean',
					fieldDataType: 'BOOLEAN',
					operator: 'true',
				},
				{description: 'Cold accounts'}
			),
		});

		expect(screen.queryByLabelText(/value/i)).toBeNull();
		expect(screen.getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('hides the value input and marks configured for a value-less operator', () => {
		renderPanel({
			stageConfig: withCondition(
				{
					field: 'account.annualRevenue',
					fieldDataCategory: 'Number',
					fieldDataType: 'NUMERIC',
					operator: 'is-unknown',
				},
				{description: 'Cold accounts'}
			),
		});

		expect(screen.queryByLabelText(/value/i)).toBeNull();
		expect(screen.getByText(/^configured$/i)).toBeInTheDocument();
	});

	it('resets the operator and value when the field changes', () => {
		const onChange = jest.fn();

		renderPanel({
			onChange,
			stageConfig: withCondition({
				conditionValue: 'true',
				field: 'account.industry',
				fieldDataCategory: 'Text',
				fieldDataType: 'STRING',
				operator: 'is',
			}),
		});

		fireEvent.click(screen.getByText(/^industry$/i));
		fireEvent.click(screen.getByText(/^annual revenue$/i));

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({
						conditionValue: null,
						field: 'account.annualRevenue',
						fieldDataCategory: 'Number',
						fieldDataType: 'NUMERIC',
						operator: null,
					}),
				],
			})
		);
	});

	it('calls onChange when the max-time toggle is switched off', () => {
		const onChange = jest.fn();

		const {container} = renderPanel({onChange});

		fireEvent.click(container.querySelector('input.toggle-switch-check')!);

		expect(onChange).toHaveBeenCalledWith({
			...baseValue,
			maxTimeEnabled: false,
		});
	});

	const unresolvableField = {
		dataCategory: null,
		dataType: 'STRING',
		description: '',
		displayName: 'Uncategorized Field',
		id: 'account.uncategorized',
		name: 'account.uncategorized',
		parentField: null,
		tableName: 'account',
	} as unknown as ICatalogField;

	it('offers a field whose data category only differs in casing', () => {
		renderPanel({
			fields: [
				{
					...mockFields[0],
					dataCategory: 'TEXT',
				} as unknown as ICatalogField,
			],
		});

		fireEvent.click(screen.getByText('Select Attribute'));

		expect(screen.getByText(/^industry$/i)).toBeInTheDocument();
	});

	it('leaves out a field no condition can be built from', () => {
		renderPanel({fields: [...mockFields, unresolvableField]});

		fireEvent.click(screen.getByText('Select Attribute'));

		expect(screen.getByText(/^industry$/i)).toBeInTheDocument();
		expect(screen.queryByText('Uncategorized Field')).toBeNull();
	});

	const unlabeledField: ICatalogField = {
		dataCategory: 'Text',
		dataType: 'STRING',
		description: null,
		displayName: null,
		id: 'accountName',
		name: 'accountName',
		parentField: null,
		tableName: 'account',
	};

	it('falls back to the field name when the catalog omits a label', () => {
		renderPanel({fields: [...mockFields, unlabeledField]});

		fireEvent.click(screen.getByText('Select Attribute'));

		expect(screen.getByText('accountName')).toBeInTheDocument();
	});

	it('names a selected field that has no label', () => {
		renderPanel({
			fields: [...mockFields, unlabeledField],
			stageConfig: withCondition({field: 'accountName'}),
		});

		expect(screen.getByText('accountName')).toBeInTheDocument();
	});

	it('orders the offered fields by their visible label', () => {
		renderPanel({fields: [...mockFields, unlabeledField]});

		fireEvent.click(screen.getByText('Select Attribute'));

		const labels = screen
			.getAllByRole('option')
			.map((option) => option.textContent);

		expect(labels).toEqual(
			[...labels].sort((a, b) => a!.localeCompare(b!))
		);
	});

	it('still names a selected field that is no longer offered', () => {
		renderPanel({
			fields: [...mockFields, unresolvableField],
			stageConfig: withCondition({field: 'account.uncategorized'}),
		});

		expect(screen.getByText('Uncategorized Field')).toBeInTheDocument();
	});
	it('adds a condition row when Add Trigger is clicked', () => {
		const onChange = jest.fn();

		renderPanel({onChange});

		fireEvent.click(screen.getByText(/add.trigger/i));

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({field: null}),
					expect.objectContaining({field: null}),
				],
			})
		);
	});

	it('joins the conditions with AND while matching on all', () => {
		renderPanel({
			stageConfig: withConditions([textCondition, textCondition]),
		});

		expect(screen.getByText(/^and$/i)).toBeInTheDocument();
		expect(screen.queryByText(/^or$/i)).toBeNull();
	});

	it('joins the conditions with OR while matching on any', () => {
		renderPanel({
			stageConfig: withConditions([textCondition, textCondition], {
				matchLogic: MatchLogic.Any,
			}),
		});

		expect(screen.getByText(/^or$/i)).toBeInTheDocument();
		expect(screen.queryByText(/^and$/i)).toBeNull();
	});

	it('shows no connector while the stage holds a single condition', () => {
		renderPanel({stageConfig: withCondition(textCondition)});

		expect(screen.queryByText(/^and$/i)).toBeNull();
		expect(screen.queryByText(/^or$/i)).toBeNull();
	});

	it('disables the match logic picker while a stage holds one condition', () => {
		renderPanel({stageConfig: withCondition(textCondition)});

		expect(screen.getByLabelText(/match.logic/i)).toBeDisabled();
	});

	it('enables the match logic picker once a stage holds two conditions', () => {
		renderPanel({
			stageConfig: withConditions([textCondition, textCondition]),
		});

		expect(screen.getByLabelText(/match.logic/i)).toBeEnabled();
	});

	it('persists the chosen match logic', () => {
		const onChange = jest.fn();

		renderPanel({
			onChange,
			stageConfig: withConditions([textCondition, textCondition]),
		});

		fireEvent.click(screen.getByLabelText(/match.logic/i));
		fireEvent.click(screen.getByText(/^any$/i));

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({matchLogic: MatchLogic.Any})
		);
	});

	it('offers no remove control while a stage holds one condition', () => {
		renderPanel({stageConfig: withCondition(textCondition)});

		expect(screen.queryByLabelText(/remove/i)).toBeNull();
	});

	it('offers a remove control on every condition but the first', () => {
		renderPanel({
			stageConfig: withConditions([textCondition, textCondition]),
		});

		expect(screen.getAllByLabelText(/remove/i)).toHaveLength(1);
	});

	it('removes the condition its remove control belongs to', () => {
		const onChange = jest.fn();

		renderPanel({
			onChange,
			stageConfig: withConditions([
				textCondition,
				{...textCondition, conditionValue: 'Finance'},
			]),
		});

		fireEvent.click(screen.getByLabelText(/remove/i));

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({conditionValue: 'Retail'}),
				],
			})
		);
	});

	it('edits the condition the changed row belongs to', () => {
		const onChange = jest.fn();

		renderPanel({
			onChange,
			stageConfig: withConditions([
				textCondition,
				{...textCondition, conditionValue: 'Finance'},
			]),
		});

		fireEvent.change(screen.getAllByLabelText(/value/i)[1], {
			target: {value: 'Energy'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({
				conditions: [
					expect.objectContaining({conditionValue: 'Retail'}),
					expect.objectContaining({conditionValue: 'Energy'}),
				],
			})
		);
	});
});
