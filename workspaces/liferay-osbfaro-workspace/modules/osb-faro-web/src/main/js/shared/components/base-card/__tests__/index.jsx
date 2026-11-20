import BaseCard from '../index';
import mockStore from 'test/mock-store';
import React from 'react';
import {MockedProvider} from '@apollo/client/testing';
import {Provider} from 'react-redux';
import {render} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';

const Wrapper = ({children}) => (
	<Provider store={mockStore()}>
		<MockedProvider addTypename={false} freezeResults={false}>
			{children}
		</MockedProvider>
	</Provider>
);

describe('BaseCard', () => {
	it('should render component', () => {
		const {container} = render(
			<WorkspacePage><Wrapper>
				<BaseCard className='my-component-classname' label='My title'>
					{() => <div>{'My body component'}</div>}
				</BaseCard>
			</Wrapper></WorkspacePage>
		);

		expect(container).toMatchSnapshot();
	});

	it('should render component with custom Header', () => {
		const Header = () => <div>{'My custom header component'}</div>;

		const {getByText} = render(
			<WorkspacePage><Wrapper>
				<BaseCard Header={Header} label='My title'>
					{() => <div>{'My body component'}</div>}
				</BaseCard>
			</Wrapper></WorkspacePage>
		);

		expect(getByText('My body component')).toBeInTheDocument();
	});

	it('should return the props in Body component', () => {
		let customBodyProps = {};

		render(
			<WorkspacePage><Wrapper>
				<BaseCard label='My title'>
					{props => {
						customBodyProps = props;

						return <div>{'My custom body component'}</div>;
					}}
				</BaseCard>
			</Wrapper></WorkspacePage>
		);

		expect(customBodyProps).toEqual(
			expect.objectContaining({
				experienceId: null,
				filters: expect.any(Object),
				interval: expect.any(String),
				onChangeInterval: expect.any(Function),
				rangeSelectors: expect.any(Object),
				router: expect.any(Object)
			})
		);
	});

	it('should render a Card Header with an interval selector', () => {
		const {container, getByText} = render(
			<WorkspacePage><Wrapper>
				<BaseCard label='My title' showInterval>
					{() => <div>{'My body component'}</div>}
				</BaseCard>
			</Wrapper></WorkspacePage>
		);

		expect(container.querySelector('.interval-selector-root')).toBeTruthy();
		expect(getByText('D')).toBeInTheDocument();
		expect(getByText(/^w$/i)).toBeInTheDocument();
		expect(getByText(/^m$/i)).toBeInTheDocument();
	});
});
