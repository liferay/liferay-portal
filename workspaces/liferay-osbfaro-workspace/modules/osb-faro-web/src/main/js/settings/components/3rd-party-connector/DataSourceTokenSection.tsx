import Loading from 'shared/components/Loading';
import moment from 'moment';
import React, {useEffect, useRef, useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {CopyInputValue} from '../CopyInputValue';
import {ExpirationPeriod} from 'shared/util/constants';
import {
	fetchDataSourceTokens,
	generateDataSourceToken,
} from 'shared/api/connector';
import {getDateNow} from 'shared/util/date';
import {Text} from '@clayui/core';

export interface IDataSourceToken {
	createDate: string;
	expirationDate: string;
	lastAccessDate: string | null;
	ownerName?: string;
	token: string;
}

const MASK = '••••••••••••';

const maskToken = (token: string) => `${MASK}${token.slice(-4)}`;

const isExpired = (expirationDate: string) =>
	moment.utc(expirationDate).isSameOrBefore(getDateNow());

interface IDataSourceTokenSectionProps {
	canManageTokens: boolean;
	dataSourceId: string;
	groupId: string;
	type: string;
}

const DataSourceTokenSection: React.FC<IDataSourceTokenSectionProps> = ({
	canManageTokens,
	dataSourceId,
	groupId,
	type,
}) => {
	const [loading, setLoading] = useState(canManageTokens);
	const [token, setToken] = useState('');

	const requested = useRef(false);

	useEffect(() => {
		if (!canManageTokens || requested.current) {
			return;
		}

		requested.current = true;

		const findActiveToken = async () => {
			const tokens: IDataSourceToken[] = await fetchDataSourceTokens({
				dataSourceId,
				groupId,
				type,
			});

			return (Array.isArray(tokens) ? tokens : []).find(
				({expirationDate}) => !isExpired(expirationDate)
			);
		};

		const loadToken = async () => {
			try {
				let activeToken = await findActiveToken();

				if (!activeToken) {
					await generateDataSourceToken({
						dataSourceId,
						expiresIn: ExpirationPeriod.In1Year,
						groupId,
						type,
					});

					activeToken = await findActiveToken();
				}

				setToken(activeToken?.token ?? '');
			}
			catch (error) {
				addAlert({
					alertType: Alert.Types.Error,
					message:
						(error as Error)?.message ||
						Liferay.Language.get(
							'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
						),
					timeout: false,
				});
			}
			finally {
				setLoading(false);
			}
		};

		loadToken();
	}, [canManageTokens, dataSourceId, groupId, type]);

	if (!canManageTokens) {
		return (
			<Text color="secondary" size={3}>
				{Liferay.Language.get(
					'only-workspace-administrators-can-manage-api-tokens'
				)}
			</Text>
		);
	}

	if (loading) {
		return <Loading spacer />;
	}

	if (!token) {
		return null;
	}

	return (
		<CopyInputValue
			displayValue={maskToken(token)}
			title={Liferay.Language.get('api-token')}
			value={token}
		/>
	);
};

export default DataSourceTokenSection;
