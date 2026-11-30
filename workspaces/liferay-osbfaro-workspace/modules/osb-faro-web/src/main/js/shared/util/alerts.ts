import {Alert} from 'shared/types';

const DEFAULT_TIMEOUT = 4000;

const TOAST_TYPES = {
	[Alert.Types.Alert]: 'info',
	[Alert.Types.Default]: 'info',
	[Alert.Types.Error]: 'danger',
	[Alert.Types.Pending]: 'secondary',
	[Alert.Types.Success]: 'success',
	[Alert.Types.Warning]: 'warning',
} as const;

interface IAlert {
	alertType: Alert.Types;
	id?: string;
	message?: string | string[];
	messageHTML?: string;
	timeout?: boolean | number;
}

/**
 * Shows a toast that stays when the page navigates. Only pass markup the app
 * builds itself in `messageHTML`; `message` is escaped.
 */
export function addAlert({
	alertType,
	id,
	message,
	messageHTML,
	timeout = true,
}: IAlert) {
	let autoClose: boolean | number = false;

	if (timeout && alertType !== Alert.Types.Pending) {
		autoClose = typeof timeout === 'number' ? timeout : DEFAULT_TIMEOUT;
	}

	Liferay.Util.openToast({
		autoClose,

		// XSS: messageHTML is escaped by its callers, which escape every part before building the markup

		message:
			messageHTML ??
			Liferay.Util.escapeHTML(
				Array.isArray(message) ? message.join('') : message ?? ''
			),
		...(id && {renderData: {componentId: id}}),
		type: TOAST_TYPES[alertType],
	});
}

export function removeAlert(id: string) {
	Liferay.destroyComponent(id);
}
