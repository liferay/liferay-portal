import Alert from '@clayui/alert';
import ClayIcon from 'shared/components/Icon';
import Conjunction, {getConjunctionLabel} from './Conjunction';
import CriteriaRow from './CriteriaRow';
import DropZone from './DropZone';
import EmptyDropZone from './EmptyDropZone';
import getCN from 'classnames';
import GroupOperator, {getGroupOperatorLabel} from './GroupOperator';
import React, {Fragment} from 'react';
import {
	NESTED_OR_LIMIT_ALERT,
	SEQUENTIAL_LIMIT_ALERT,
} from '../utils/constants';
import {
	ConnectDragPreview,
	ConnectDragSource,
	DragSource as dragSource,
} from 'react-dnd';
import {Criterion, CriterionGroup, OnMove} from '../utils/types';
import {DragTypes} from '../utils/drag-types';
import {
	addCriterionAtIndex,
	getChildGroupIds,
	getNestedOrLimitState,
	getSequentialLimitState,
	isCriterionGroup,
} from '../utils/utils';
import {replaceAtIndex, replaceWithMultipleAtIndex} from 'shared/util/array';
import {isArray} from 'lodash';
import {KeyboardMovementContext} from '../context/keyboardMovement';
import {isKeyboardTarget} from '../utils/keyboardMovement';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';

/**
 * Passes the required values to the drop target.
 * This method must be called `beginDrag`.
 */
const beginDrag = ({
	criteria,
	index,
	parentGroupId,
}: {
	criteria: CriterionGroup;
	index: number;
	parentGroupId: string;
}): object => {
	const childGroupIds = getChildGroupIds(criteria);

	return {
		childGroupIds,
		criteriaGroupId: parentGroupId,
		criterion: criteria,
		index,
	};
};

/**
 * A function that decorates the passed in component with the drag source HOC.
 * This was separated out since this function needed to be called again for the
 * nested groups.
 * @param {React.Component} component The component to decorate.
 */
const withDragSource = dragSource(
	DragTypes.CriteriaGroup,
	{
		beginDrag,
	},
	(connect, monitor) => ({
		connectDragPreview: connect.dragPreview(),
		connectDragSource: connect.dragSource(),
		dragging: monitor.isDragging(),
	})
);

interface ICriteriaGroupProps {
	channelId: string;
	connectDragPreview: ConnectDragPreview;
	connectDragSource: ConnectDragSource;
	criteria: CriterionGroup;
	criteriaGroupId: string;
	dragging?: boolean;
	groupId: string;
	id?: string;
	index?: number;
	onChange: (newCriterionGroup: CriterionGroup) => void;
	onMove: OnMove;
	parentGroupId?: string;
	root?: boolean;
	segmentCategory: SegmentCategories;
	segmentType: SegmentTypes;
	sequential: boolean;
	stepNumber?: number;
}

class CriteriaGroup extends React.Component<ICriteriaGroupProps> {
	static contextType = KeyboardMovementContext;

	static defaultProps = {
		root: false,
	};

	declare context: React.ContextType<typeof KeyboardMovementContext>;

	private NestedCriteriaGroupWithDrag: React.ComponentType<any>;

	constructor(props: ICriteriaGroupProps) {
		super(props);

		this.NestedCriteriaGroupWithDrag = withDragSource(
			CriteriaGroup
		) as React.ComponentType<any>;

		this.handleCriterionAdd = this.handleCriterionAdd.bind(this);
		this.handleCriterionDelete = this.handleCriterionDelete.bind(this);
		this.handleOperatorChange = this.handleOperatorChange.bind(this);
	}

	handleOperatorChange(conjunctionName: string) {
		const {criteria, onChange} = this.props;

		onChange({
			...criteria,
			conjunctionName,
		});
	}

	/**
	 * Adds a new criterion in a group at the specified index. If the criteria
	 * was previously empty and is being added to the root group, a new group
	 * will be added as well. If the criteria is being duplicated, it will
	 * use the previous values as the default values.
	 * @param {number} index The position the criterion will be inserted in.
	 * @param {object} criterion The criterion that will be added.
	 * @memberof CriteriaGroup
	 */
	handleCriterionAdd(index: number, criterion: Criterion) {
		const {criteria, onChange} = this.props;

		onChange(addCriterionAtIndex(criteria, index, criterion));
	}

	handleCriterionChange(index: number) {
		return (newCriterion: Criterion | Criterion[]) => {
			const {
				criteria: {conjunctionName, criteriaGroupId, items},
				onChange,
			} = this.props;

			onChange({
				conjunctionName,
				criteriaGroupId,
				items: isArray(newCriterion)
					? replaceWithMultipleAtIndex(
							newCriterion,
							[...items],
							index
						)
					: replaceAtIndex([...items], index, newCriterion),
			});
		};
	}

	handleCriterionDelete(index: number) {
		const {criteria, onChange} = this.props;

		onChange({
			...criteria,
			items: criteria.items.filter(
				(_fItem: unknown, fIndex: number) => fIndex !== index
			),
		});
	}

	getListLabel(singleRow: boolean) {
		const {criteria, root, sequential} = this.props;

		if (sequential) {
			return undefined;
		}

		if (!singleRow) {
			return getGroupOperatorLabel(criteria.conjunctionName);
		}

		return root ? Liferay.Language.get('segment-criteria') : undefined;
	}

	isCriteriaEmpty() {
		const {criteria} = this.props;

		return criteria ? !criteria.items.length : true;
	}

	renderConjunction(index: number, disabled: boolean) {
		const {criteria, criteriaGroupId, id, onMove, sequential} = this.props;

		return (
			<>
				<DropZone
					before
					criteriaGroupId={criteriaGroupId}
					disabled={disabled}
					dropIndex={index}
					id={id}
					onCriterionAdd={this.handleCriterionAdd}
					onMove={onMove}
				/>

				<Conjunction
					conjunctionName={criteria.conjunctionName}
					sequential={sequential}
				/>

				<DropZone
					criteriaGroupId={criteriaGroupId}
					disabled={disabled}
					dropIndex={index}
					id={id}
					onCriterionAdd={this.handleCriterionAdd}
					onMove={onMove}
				/>
			</>
		);
	}

	renderCriterion(
		criterion: Criterion | CriterionGroup,
		index: number,
		disabled: boolean
	) {
		const {
			channelId,
			criteria,
			criteriaGroupId,
			groupId,
			id,
			onMove,
			root,
			segmentCategory,
			segmentType,
			sequential,
		} = this.props;

		const criterionGroup = isCriterionGroup(criterion);
		const hasMultipleTopLevel = (criteria?.items?.length ?? 0) > 1;
		const stepNumber =
			root && sequential && hasMultipleTopLevel
				? index + 1
				: this.props.stepNumber;

		// The conjunction drawn between the items is hidden from screen
		// readers, so each item after the first announces it in its name.

		const precedingConjunction =
			!sequential && index > 0
				? getConjunctionLabel(criteria.conjunctionName)
				: undefined;

		const classes = getCN('criterion', {
			'criterion-group': criterionGroup,
		});

		const NestedCriteriaGroupWithDrag = this.NestedCriteriaGroupWithDrag;

		// A list holds only its items, so the conjunction before an item is
		// drawn inside that item. Screen readers that number the items by
		// their position among the children of the list depend on it.

		return (
			<div className={classes} role={sequential ? undefined : 'listitem'}>
				{!sequential &&
					index > 0 &&
					this.renderConjunction(index, disabled)}

				{criterionGroup ? (
					<NestedCriteriaGroupWithDrag
						channelId={channelId}
						criteria={criterion}
						criteriaGroupId={criterion.criteriaGroupId}
						groupId={groupId}
						id={id}
						index={index}
						onChange={this.handleCriterionChange(index)}
						onMove={onMove}
						parentGroupId={criteriaGroupId}
						segmentCategory={segmentCategory}
						segmentType={segmentType}
						sequential={sequential}
						stepNumber={stepNumber}
					/>
				) : (
					<CriteriaRow
						channelId={channelId}
						criteriaGroupId={criteriaGroupId}
						criterion={criterion}
						disabled={!root && !!sequential}
						groupId={groupId}
						id={id}
						index={index}
						keyboardTarget={isKeyboardTarget(
							this.context.target,
							criteriaGroupId,
							index,
							true
						)}
						onAdd={this.handleCriterionAdd}
						onChange={this.handleCriterionChange(index)}
						onDelete={this.handleCriterionDelete}
						onMove={onMove}
						precedingConjunction={precedingConjunction}
						segmentCategory={segmentCategory}
						segmentType={segmentType}
						sequential={sequential}
						stepNumber={stepNumber}
					/>
				)}

				<DropZone
					criteriaGroupId={criteriaGroupId}
					disabled={disabled}
					dropIndex={index + 1}
					id={id}
					keyboardAnchor
					onCriterionAdd={this.handleCriterionAdd}
					onMove={onMove}
				/>
			</div>
		);
	}

	render() {
		const {
			connectDragPreview,
			connectDragSource,
			criteria,
			criteriaGroupId,
			dragging,
			id,
			onMove,
			root,
			sequential,
		} = this.props;

		const sequentialLimitState =
			sequential && root ? getSequentialLimitState(criteria) : null;
		const nestedOrLimitState =
			sequential && !root ? getNestedOrLimitState(criteria) : null;
		const alertConfig = sequentialLimitState
			? SEQUENTIAL_LIMIT_ALERT[sequentialLimitState]
			: nestedOrLimitState
				? NESTED_OR_LIMIT_ALERT[nestedOrLimitState]
				: null;
		const atLimit = !!alertConfig;

		const singleRow =
			criteria && criteria.items && criteria.items.length === 1;

		const classes = getCN(
			'sheet',
			{
				'criteria-group-root': criteria,
				'criteria-group-with-operator': !sequential && !singleRow,
			},
			`criteria-group-item${root ? '-root' : ''}`,
			{
				'dnd-drag': dragging,
			}
		);
		if (this.isCriteriaEmpty()) {
			return (
				<EmptyDropZone
					id={id}
					onCriterionAdd={this.handleCriterionAdd}
				/>
			);
		}

		const hasOperator = !sequential && !singleRow;

		return connectDragPreview(
			<div className={classes}>
				<>
					<DropZone
						criteriaGroupId={criteriaGroupId}
						disabled={atLimit}
						dropIndex={0}
						id={id}
						keyboardAnchor
						onCriterionAdd={this.handleCriterionAdd}
						onMove={onMove}
					/>

					{singleRow &&
						!root &&
						connectDragSource(
							<div className="align-items-center criteria-group-drag-icon d-flex drag-icon h-100 position-absolute">
								<ClayIcon className="icon-root" symbol="drag" />
							</div>
						)}

					{hasOperator && (
						<GroupOperator
							conjunctionName={criteria.conjunctionName}
							id={`${criteriaGroupId}-operator`}
							onChange={this.handleOperatorChange}
						/>
					)}

					<div
						aria-label={this.getListLabel(singleRow)}
						className="criteria-group-items"
						role={sequential ? undefined : 'list'}
					>
						{isCriterionGroup(criteria) &&
							criteria.items.map((criterion, index) => (
								<Fragment
									key={`${criteriaGroupId}-${
										isCriterionGroup(criterion)
											? criterion.criteriaGroupId
											: criterion.rowId
									}`}
								>
									{sequential &&
										index !== 0 &&
										this.renderConjunction(index, atLimit)}

									{this.renderCriterion(
										criterion,
										index,
										atLimit
									)}
								</Fragment>
							))}
					</div>

					{alertConfig && (
						<Alert
							className="text-center my-3"
							displayType={alertConfig.color}
							variant="feedback"
						>
							{alertConfig.text}
						</Alert>
					)}
				</>
			</div>
		);
	}
}

export default withDragSource(CriteriaGroup);
