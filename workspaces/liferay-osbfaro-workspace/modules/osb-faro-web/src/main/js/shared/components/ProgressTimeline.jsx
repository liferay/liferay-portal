import ClayIcon from 'shared/components/Icon';
import ClayLink from '@clayui/link';
import getCN from 'classnames';
import React from 'react';
import {PropTypes} from 'prop-types';

class ProgressTimeline extends React.Component {
	static propTypes = {
		activeIndex: PropTypes.number,
		className: PropTypes.string,
		items: PropTypes.array
	};

	wrapWithLink(content, href, i) {
		return (
			<ClayLink key={i} href={href}>
				{content}
			</ClayLink>
		);
	}

	render() {
		const {activeIndex, className, items} = this.props;

		return (
			<div className={getCN('timeline-root', className)}>
				{items.map(({href, title}, i) => {
					const active = activeIndex === i;
					const previousStep = activeIndex > i;

					const step = i + 1;

					const content = (
						<div
							className={getCN('step', {
								active,
								'previous-step': previousStep
							})}
							key={i}
						>
							<div className='title'>{title}</div>

							<div className='circle'>
								{!previousStep && step}

								{previousStep && (
									<ClayIcon
										className='icon-root'
										symbol='check'
									/>
								)}
							</div>
						</div>
					);

					return [
						href ? this.wrapWithLink(content, href, i) : content,
						items.length !== i + 1 && (
							<span
								className={getCN('bar', {filled: previousStep})}
								key={`bar-${i}`}
							/>
						)
					];
				})}
			</div>
		);
	}
}

export default ProgressTimeline;
