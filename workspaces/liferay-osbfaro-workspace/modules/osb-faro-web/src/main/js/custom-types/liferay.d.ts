declare namespace Liferay.Util {

	// eslint-disable-next-line @typescript-eslint/no-unused-vars
	const openToast: (options: {
		autoClose?: boolean | number;
		message?: string;
		renderData?: {componentId?: string};
		title?: string;
		type?: 'danger' | 'info' | 'secondary' | 'success' | 'warning';
	}) => void;
}
