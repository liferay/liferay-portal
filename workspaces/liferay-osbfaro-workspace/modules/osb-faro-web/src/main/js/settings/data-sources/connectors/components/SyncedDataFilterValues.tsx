import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React from 'react';
import {ClayCheckbox} from '@clayui/form';
import {fetchDataSourceEntityFilterValues} from '../queries/fetchDataSourceEntityFilterValues';
import {sub} from 'shared/util/lang';
import {SyncedDataEntity} from '../utils/types';
import {useRequest} from 'shared/hooks/useRequest';

interface ISyncedDataFilterValuesProps {
	dataSourceId: string;
	entity: SyncedDataEntity;
	groupId: string;
	onChange: (values: string[]) => void;
	values: string[];
}

export const SyncedDataFilterValues: React.FC<ISyncedDataFilterValuesProps> = ({
	dataSourceId,
	entity,
	groupId,
	onChange,
	values,
}) => {
	const {data, error, loading} = useRequest({
		dataSourceFn: fetchDataSourceEntityFilterValues,
		variables: {entityType: entity.entityType, groupId, id: dataSourceId},
	});

	const toggleValue = (value: string) =>
		onChange(
			values.includes(value)
				? values.filter((currentValue) => currentValue !== value)
				: [...values, value]
		);

	return (
		<div className="border-top mt-3 pt-3">
			<p className="text-secondary">
				{sub(Liferay.Language.get('select-which-types-of-x-to-sync'), [
					entity.label,
				])}
			</p>

			{!values.length && (
				<p className="text-warning">
					{sub(
						Liferay.Language.get(
							'no-types-are-selected,-so-no-x-will-sync'
						),
						[entity.label]
					)}
				</p>
			)}

			{loading && <Loading />}

			{error && (
				<ErrorAlert
					message={Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					)}
				/>
			)}

			{data?.map(({description, label, value}) => (
				<div key={value}>
					<ClayCheckbox
						checked={values.includes(value)}
						label={label}
						onChange={() => toggleValue(value)}
					/>

					{description && (
						<small className="d-block mb-2 ml-4 text-secondary">
							{description}
						</small>
					)}
				</div>
			))}
		</div>
	);
};

export default SyncedDataFilterValues;
