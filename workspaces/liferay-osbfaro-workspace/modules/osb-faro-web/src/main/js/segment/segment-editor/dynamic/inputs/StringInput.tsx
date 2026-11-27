import * as API from 'shared/api';
import AutocompleteInput from 'shared/components/AutocompleteInput';
import Form from 'shared/components/form';
import getCN from 'classnames';
import React from 'react';
import {ISegmentEditorInputBase} from '../utils/types';
import {isNull} from 'lodash';
import {isValid} from '../utils/utils';
import {Option, Picker} from '@clayui/core';
import {
	IPaginatedDataSourceParams,
	IPaginatedDataSourceResult,
} from 'shared/hooks/usePaginatedRequest';

interface IStringInputProps extends ISegmentEditorInputBase {
	touched: boolean;
	valid: boolean;
	value: string;
}

export default class StringInput extends React.Component<IStringInputProps> {
	constructor(props: IStringInputProps) {
		super(props);
		this.fieldValuesDataSourceFn = this.fieldValuesDataSourceFn.bind(this);
		this.handleBlur = this.handleBlur.bind(this);
		this.handleChange = this.handleChange.bind(this);
	}

	fieldValuesDataSourceFn({
		page,
		pageSize,
		query,
	}: IPaginatedDataSourceParams): Promise<IPaginatedDataSourceResult> {
		const {
			channelId,
			groupId,
			property: {id},
		} = this.props;

		return API.individuals.fetchFieldValues({
			channelId,
			delta: pageSize,
			fieldMappingFieldName: id,
			groupId,
			page,
			query,
		});
	}

	handleBlur() {
		const {onChange, value} = this.props;

		onChange({touched: true, valid: isValid(value)});
	}

	handleChange(value: string | React.Key) {
		this.props.onChange({valid: isValid(value), value: String(value)});
	}

	render() {
		const {
			className,
			displayValue,
			operatorRenderer: OperatorDropdown,
			property: {entityName, options = []},
			touched,
			valid,
			value,
		} = this.props;

		const showError = !valid && touched;

		return (
			<div className="criteria-statement">
				<Form.Group autoFit>
					<Form.GroupItem className="entity-name" label shrink>
						{entityName}
					</Form.GroupItem>

					<Form.GroupItem className="display-value" label shrink>
						{displayValue}
					</Form.GroupItem>

					<OperatorDropdown />

					{!isNull(value) && (
						<Form.GroupItem>
							{options.length === 0 ? (
								<AutocompleteInput
									aria-invalid={showError || undefined}
									className={getCN(className, {
										'has-error': showError,
									})}
									data-testid="value-input"
									onBlur={this.handleBlur}
									onChange={this.handleChange}
									paginatedDataSourceFn={
										this.fieldValuesDataSourceFn
									}
									value={value}
								/>
							) : (
								<Picker
									className={getCN({
										'has-error': showError,
									})}
									data-testid="value-select"
									items={
										options.map(({label, value}) => ({
											label,
											value,
										})) as {label: string; value: string}[]
									}
									onBlur={this.handleBlur}
									onSelectionChange={this.handleChange}
									selectedKey={value}
								>
									{({label, value}) => (
										<Option key={value}>{label}</Option>
									)}
								</Picker>
							)}
						</Form.GroupItem>
					)}
				</Form.Group>
			</div>
		);
	}
}
