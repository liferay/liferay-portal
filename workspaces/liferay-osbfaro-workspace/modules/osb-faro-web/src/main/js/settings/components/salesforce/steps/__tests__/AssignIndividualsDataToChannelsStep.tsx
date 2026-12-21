import React from 'react';
import {AssignIndividualsDataToPropertiesStep} from '../AssignIndividualsDataToChannelsStep';
import {DataSourceTypes} from 'shared/util/constants';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

const useWizardPageMock = jest.fn();

let mockSelectChannelsModalProps: any;

jest.mock('shared/components/modals/SelectChannelsModal', () => ({
	__esModule: true,
	default: (props: any) => {
		mockSelectChannelsModalProps = props;

		return <div data-testid="select-channels-modal" />;
	},
}));

jest.mock('settings/components/base-page/WizardPageContext', () => ({
	useWizardPage: () => useWizardPageMock(),
}));

const mockDataSource = (providerType: DataSourceTypes) => ({
	id: '42',
	provider: {get: () => undefined},
	providerType,
});

const defaultProps = {
	addAlert: jest.fn(),
	onPrev: jest.fn(),
	onSubmit: jest.fn(),
	updateDataSourceFn: jest.fn(),
};

const openSelectChannelsModal = () => {
	render(
		<AssignIndividualsDataToPropertiesStep {...(defaultProps as any)} />,
		{wrapper: WorkspacePage}
	);

	expect(screen.queryByTestId('select-channels-modal')).toBeNull();

	fireEvent.click(screen.getByText(Liferay.Language.get('select')));

	expect(screen.getByTestId('select-channels-modal')).toBeInTheDocument();

	return mockSelectChannelsModalProps;
};

const createDataSourceFn = jest.fn();
const onCancel = jest.fn();
const onSubmit = jest.fn();
const updateDataSourceFn = jest.fn();

const CreateStep = () => (
	<WorkspacePage>
		<AssignIndividualsDataToPropertiesStep
			createDataSourceFn={createDataSourceFn}
			onCancel={onCancel}
			onPrev={jest.fn()}
			onSubmit={onSubmit}
			updateDataSourceFn={updateDataSourceFn}
		/>
	</WorkspacePage>
);

describe('AssignIndividualsDataToPropertiesStep', () => {
	it('should preselect the properties syncing a site for a Demandbase data source', () => {
		useWizardPageMock.mockReturnValue({
			dataSource: mockDataSource(DataSourceTypes.Demandbase),
		});

		const {autoSelectFilter} = openSelectChannelsModal();

		expect(autoSelectFilter({groupsCount: 1})).toBe(true);
		expect(autoSelectFilter({groupsCount: 0})).toBe(false);
	});

	it('should not preselect any property for a non Demandbase data source', () => {
		useWizardPageMock.mockReturnValue({
			dataSource: mockDataSource(DataSourceTypes.Salesforce),
		});

		const modalProps = openSelectChannelsModal();

		expect(modalProps.autoSelectFilter).toBeUndefined();
	});

	describe('creating the data source with the properties', () => {
		beforeEach(() => {
			createDataSourceFn.mockReset();
			onCancel.mockReset();
			onSubmit.mockReset();
			updateDataSourceFn.mockReset();

			useWizardPageMock.mockReturnValue({dataSource: undefined});
		});

		it('creates the data source when there is none and does not update', async () => {
			createDataSourceFn.mockResolvedValue({id: '77'});

			render(<CreateStep />);

			fireEvent.click(
				screen.getByRole('checkbox', {
					name: /available in all properties/i,
				})
			);
			fireEvent.click(screen.getByText(/finish setup/i));

			await waitFor(() =>
				expect(createDataSourceFn).toHaveBeenCalledWith({
					channelsConfiguration: {
						channels: [],
						enableAllChannels: true,
					},
					groupId: expect.anything(),
				})
			);

			expect(updateDataSourceFn).not.toHaveBeenCalled();
			expect(onSubmit).toHaveBeenCalledWith({id: '77'});
			expect(
				screen.getByRole('button', {name: /finish setup/i})
			).toBeDisabled();
		});
	});
});
