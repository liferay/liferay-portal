/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.order.web.internal.portlet.action;

import com.liferay.account.model.AccountEntry;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.constants.CommercePortletKeys;
import com.liferay.commerce.constants.CommerceWebKeys;
import com.liferay.commerce.context.CommerceContext;
import com.liferay.commerce.currency.util.CommercePriceFormatter;
import com.liferay.commerce.inventory.constants.CommerceInventoryConstants;
import com.liferay.commerce.inventory.model.CommerceInventoryBookedQuantity;
import com.liferay.commerce.inventory.service.CommerceInventoryBookedQuantityLocalService;
import com.liferay.commerce.inventory.type.CommerceInventoryAuditTypeRegistry;
import com.liferay.commerce.inventory.type.constants.CommerceInventoryAuditTypeConstants;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.model.CommerceShipment;
import com.liferay.commerce.order.CommerceOrderHttpHelper;
import com.liferay.commerce.order.engine.CommerceOrderEngine;
import com.liferay.commerce.payment.engine.CommercePaymentEngine;
import com.liferay.commerce.service.CommerceAddressService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceOrderService;
import com.liferay.commerce.service.CommerceShipmentService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;
import jakarta.portlet.PortletRequest;

import java.io.IOException;

import java.math.BigDecimal;

import java.util.Calendar;
import java.util.Date;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alessio Antonio Rendina
 * @author Andrea Di Giorgi
 */
@Component(
	property = {
		"jakarta.portlet.name=" + CommercePortletKeys.COMMERCE_ORDER,
		"mvc.command.name=/commerce_order/edit_commerce_order"
	},
	service = MVCActionCommand.class
)
public class EditCommerceOrderMVCActionCommand extends BaseMVCActionCommand {

	@Override
	protected void doProcessAction(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		String cmd = ParamUtil.getString(actionRequest, Constants.CMD);

		try {
			if (cmd.equals(Constants.DELETE)) {
				_deleteCommerceOrders(actionRequest);
			}
			else if (cmd.equals("addBillingAddress")) {
				_addBillingAddress(actionRequest);
			}
			else if (cmd.equals("addShippingAddress")) {
				_addShippingAddress(actionRequest);
			}
			else if (cmd.equals("customFields")) {
				updateCustomFields(actionRequest);
			}
			else if (cmd.equals("name")) {
				_updateName(actionRequest);
			}
			else if (cmd.equals("orderSummary")) {
				_updateOrderSummary(actionRequest);
			}
			else if (cmd.equals("paymentMethod")) {
				_updatePaymentMethod(actionRequest);
			}
			else if (cmd.equals("paymentStatus")) {
				_updatePaymentStatus(actionRequest);
			}
			else if (cmd.equals("printedNote")) {
				_updatePrintedNote(actionRequest);
			}
			else if (cmd.equals("purchaseOrderNumber")) {
				_updatePurchaseOrderNumber(actionRequest);
			}
			else if (cmd.equals("recalculateOrderSummary")) {
				_recalculateOrderSummary(actionRequest);
			}
			else if (cmd.equals("requestedDeliveryDate")) {
				_updateRequestedDeliveryDate(actionRequest);
			}
			else if (cmd.equals("selectBillingAddress")) {
				_selectBillingAddress(actionRequest);
			}
			else if (cmd.equals("selectShippingAddress")) {
				_selectShippingAddress(actionRequest);
			}
			else if (cmd.equals("totals")) {
				_updateTotals(actionRequest);
			}
			else if (cmd.equals("transition")) {
				_executeTransition(actionRequest, actionResponse);
			}
			else if (cmd.equals("updateBillingAddress")) {
				_updateBillingAddress(actionRequest);
			}
			else if (cmd.equals("updateShippingAddress")) {
				_updateShippingAddress(actionRequest);
			}
			else if (cmd.equals("updatePaymentTerms")) {
				_updatePaymentTerms(actionRequest, actionResponse);
			}
			else if (cmd.equals("updateDeliveryTerms")) {
				_updateDeliveryTerms(actionRequest, actionResponse);
			}
		}
		catch (Exception exception) {
			hideDefaultErrorMessage(actionRequest);
			hideDefaultSuccessMessage(actionRequest);

			SessionErrors.add(actionRequest, exception.getClass());

			String redirect = ParamUtil.getString(actionRequest, "redirect");

			sendRedirect(actionRequest, actionResponse, redirect);
		}
	}

	protected void updateCustomFields(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			CommerceOrder.class.getName(), actionRequest);

		commerceOrder.setExpandoBridgeAttributes(serviceContext);

		_commerceOrderService.updateCommerceOrder(commerceOrder);
	}

	private void _addBillingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		CommerceAddress commerceAddress =
			_commerceAddressService.addCommerceAddress(
				StringPool.BLANK, AccountEntry.class.getName(),
				commerceOrder.getCommerceAccountId(),
				ParamUtil.getLong(actionRequest, "countryId"),
				ParamUtil.getLong(actionRequest, "regionId"),
				ParamUtil.getString(actionRequest, "city"),
				ParamUtil.getString(actionRequest, "description"),
				ParamUtil.getString(actionRequest, "name"),
				ParamUtil.getString(actionRequest, "phoneNumber"),
				ParamUtil.getString(actionRequest, "street1"),
				ParamUtil.getString(actionRequest, "street2"),
				ParamUtil.getString(actionRequest, "street3"), StringPool.BLANK,
				CommerceAddressConstants.ADDRESS_TYPE_BILLING,
				ParamUtil.getString(actionRequest, "zip"),
				ServiceContextFactory.getInstance(
					CommerceAddress.class.getName(), actionRequest));

		_commerceOrderService.updateBillingAddress(
			commerceOrder.getCommerceOrderId(),
			commerceAddress.getCommerceAddressId());
	}

	private CommerceShipment _addShipment(
			ActionRequest actionRequest, long commerceOrderId)
		throws Exception {

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			CommerceShipment.class.getName(), actionRequest);

		return _commerceShipmentService.addCommerceShipment(
			commerceOrderId, serviceContext);
	}

	private void _addShippingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		CommerceAddress commerceAddress =
			_commerceAddressService.addCommerceAddress(
				StringPool.BLANK, AccountEntry.class.getName(),
				commerceOrder.getCommerceAccountId(),
				ParamUtil.getLong(actionRequest, "countryId"),
				ParamUtil.getLong(actionRequest, "regionId"),
				ParamUtil.getString(actionRequest, "city"),
				ParamUtil.getString(actionRequest, "description"),
				ParamUtil.getString(actionRequest, "name"),
				ParamUtil.getString(actionRequest, "phoneNumber"),
				ParamUtil.getString(actionRequest, "street1"),
				ParamUtil.getString(actionRequest, "street2"),
				ParamUtil.getString(actionRequest, "street3"), StringPool.BLANK,
				CommerceAddressConstants.ADDRESS_TYPE_SHIPPING,
				ParamUtil.getString(actionRequest, "zip"),
				ServiceContextFactory.getInstance(
					CommerceAddress.class.getName(), actionRequest));

		_commerceOrderService.updateShippingAddress(
			commerceOrder.getCommerceOrderId(),
			commerceAddress.getCommerceAddressId());
	}

	private void _checkPermission(CommerceOrder commerceOrder, String actionId)
		throws PortalException {

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		_commerceOrderModelResourcePermission.check(
			permissionChecker, commerceOrder, ActionKeys.UPDATE);

		_commerceOrderPortletResourcePermission.check(
			permissionChecker, commerceOrder.getGroupId(), actionId);
	}

	private void _deleteCommerceOrders(ActionRequest actionRequest)
		throws PortalException {

		long[] deleteCommerceOrderIds = null;

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		if (commerceOrderId > 0) {
			deleteCommerceOrderIds = new long[] {commerceOrderId};
		}
		else {
			deleteCommerceOrderIds = ParamUtil.getLongValues(
				actionRequest, "id");
		}

		for (long deleteCommerceOrderId : deleteCommerceOrderIds) {
			_commerceOrderHttpHelper.deleteCommerceOrder(
				actionRequest, deleteCommerceOrderId);
		}
	}

	private void _executeTransition(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws Exception {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		long workflowTaskId = ParamUtil.getLong(
			actionRequest, "workflowTaskId");
		String transitionName = ParamUtil.getString(
			actionRequest, "transitionName");

		if (workflowTaskId > 0) {
			_executeWorkflowTransition(
				actionRequest, commerceOrderId, transitionName, workflowTaskId);
		}
		else {
			CommerceOrder commerceOrder =
				_commerceOrderService.getCommerceOrder(commerceOrderId);

			int orderStatus = GetterUtil.getInteger(
				transitionName, commerceOrder.getOrderStatus());

			if (orderStatus == CommerceOrderConstants.ORDER_STATUS_CANCELLED) {
				for (CommerceOrderItem commerceOrderItem :
						commerceOrder.getCommerceOrderItems()) {

					long commerceInventoryBookedQuantityId =
						commerceOrderItem.
							getCommerceInventoryBookedQuantityId();

					if (commerceInventoryBookedQuantityId <= 0) {
						continue;
					}

					CommerceInventoryBookedQuantity
						commerceInventoryBookedQuantity =
							_commerceInventoryBookedQuantityLocalService.
								fetchCommerceInventoryBookedQuantity(
									commerceOrderItem.
										getCommerceInventoryBookedQuantityId());

					if (commerceInventoryBookedQuantity == null) {
						continue;
					}

					_commerceInventoryBookedQuantityLocalService.
						deleteCommerceInventoryBookedQuantity(
							_portal.getUserId(actionRequest),
							commerceOrderItem.
								getCommerceInventoryBookedQuantityId(),
							HashMapBuilder.put(
								CommerceInventoryAuditTypeConstants.ORDER_ID,
								String.valueOf(
									commerceOrderItem.getCommerceOrderId())
							).build(),
							_commerceInventoryAuditTypeRegistry.
								getCommerceInventoryAuditType(
									CommerceInventoryConstants.
										AUDIT_TYPE_CANCEL_BOOKED_QUANTITY));
				}
			}

			if ((orderStatus ==
					CommerceOrderConstants.ORDER_STATUS_PARTIALLY_SHIPPED) &&
				(commerceOrder.getOrderStatus() !=
					CommerceOrderConstants.ORDER_STATUS_ON_HOLD)) {

				CommerceShipment commerceShipment = _addShipment(
					actionRequest, commerceOrderId);

				_redirectToShipments(
					commerceShipment.getCommerceShipmentId(), actionRequest,
					actionResponse);
			}
			else {
				_commerceOrderEngine.transitionCommerceOrder(
					commerceOrder, orderStatus,
					_portal.getUserId(actionRequest), true);
			}
		}
	}

	private void _executeWorkflowTransition(
			ActionRequest actionRequest, long commerceOrderId,
			String transitionName, long workflowTaskId)
		throws Exception {

		String comment = ParamUtil.getString(actionRequest, "comment");

		_commerceOrderService.executeWorkflowTransition(
			commerceOrderId, workflowTaskId, transitionName, comment);
	}

	private void _recalculateOrderSummary(ActionRequest actionRequest)
		throws Exception {

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			ParamUtil.getLong(actionRequest, "commerceOrderId"));
		BigDecimal subtotal = BigDecimal.ZERO;
		BigDecimal subtotalDiscountAmount = BigDecimal.ZERO;

		for (CommerceOrderItem commerceOrderItem :
				commerceOrder.getCommerceOrderItems()) {

			subtotal = subtotal.add(commerceOrderItem.getFinalPrice());
			subtotalDiscountAmount = subtotalDiscountAmount.add(
				commerceOrderItem.getDiscountAmount());
		}

		BigDecimal totalDiscountAmount = commerceOrder.getTotalDiscountAmount();

		BigDecimal newTotalDiscountAmount = totalDiscountAmount.subtract(
			commerceOrder.getSubtotalDiscountAmount()
		).add(
			subtotalDiscountAmount
		);

		_commerceOrderService.updateCommerceOrderPrices(
			commerceOrder.getCommerceOrderId(),
			commerceOrder.getShippingAmount(),
			commerceOrder.getShippingDiscountAmount(),
			commerceOrder.getShippingDiscountPercentageLevel1(),
			commerceOrder.getShippingDiscountPercentageLevel2(),
			commerceOrder.getShippingDiscountPercentageLevel3(),
			commerceOrder.getShippingDiscountPercentageLevel4(), subtotal,
			subtotalDiscountAmount,
			commerceOrder.getSubtotalDiscountPercentageLevel1(),
			commerceOrder.getSubtotalDiscountPercentageLevel2(),
			commerceOrder.getSubtotalDiscountPercentageLevel3(),
			commerceOrder.getSubtotalDiscountPercentageLevel4(),
			commerceOrder.getTaxAmount(),
			subtotal.subtract(
				newTotalDiscountAmount
			).add(
				commerceOrder.getTaxAmount()
			).add(
				commerceOrder.getShippingAmount()
			).subtract(
				commerceOrder.getShippingDiscountAmount()
			),
			newTotalDiscountAmount,
			commerceOrder.getTotalDiscountPercentageLevel1(),
			commerceOrder.getTotalDiscountPercentageLevel2(),
			commerceOrder.getTotalDiscountPercentageLevel3(),
			commerceOrder.getTotalDiscountPercentageLevel4());
	}

	private void _redirectToShipments(
			long commerceShipmentId, ActionRequest actionRequest,
			ActionResponse actionResponse)
		throws Exception {

		sendRedirect(
			actionRequest, actionResponse,
			PortletURLBuilder.create(
				_portal.getControlPanelPortletURL(
					actionRequest, CommercePortletKeys.COMMERCE_SHIPMENT,
					PortletRequest.RENDER_PHASE)
			).setMVCRenderCommandName(
				"/commerce_shipment/edit_commerce_shipment"
			).setRedirect(
				ParamUtil.getString(actionRequest, "redirect")
			).setParameter(
				"commerceShipmentId", commerceShipmentId
			).buildString());
	}

	private void _selectBillingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		long addressId = ParamUtil.getLong(actionRequest, "addressId");

		_commerceOrderService.updateBillingAddress(commerceOrderId, addressId);
	}

	private void _selectShippingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		long addressId = ParamUtil.getLong(actionRequest, "addressId");

		_commerceOrderService.updateShippingAddress(commerceOrderId, addressId);
	}

	private void _updateBillingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		_commerceOrderService.updateBillingAddress(
			commerceOrderId, ParamUtil.getLong(actionRequest, "countryId"),
			ParamUtil.getLong(actionRequest, "regionId"),
			ParamUtil.getString(actionRequest, "city"),
			ParamUtil.getString(actionRequest, "description"),
			ParamUtil.getString(actionRequest, "name"),
			ParamUtil.getString(actionRequest, "street1"),
			ParamUtil.getString(actionRequest, "street2"),
			ParamUtil.getString(actionRequest, "street3"),
			ParamUtil.getString(actionRequest, "subtype"),
			ParamUtil.getString(actionRequest, "phoneNumber"),
			ParamUtil.getString(actionRequest, "zip"),
			ServiceContextFactory.getInstance(
				CommerceOrder.class.getName(), actionRequest));
	}

	private void _updateDeliveryTerms(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws IOException, PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		String commerceDeliveryTermId = ParamUtil.getString(
			actionRequest, "commerceDeliveryTermId");

		if (!Validator.isNumber(commerceDeliveryTermId)) {
			SessionErrors.add(actionRequest, "deliveryTermsInvalid");

			String redirect = ParamUtil.getString(actionRequest, "redirect");

			sendRedirect(actionRequest, actionResponse, redirect);
		}

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_commerceOrderService.updateTermsAndConditions(
			commerceOrder.getCommerceOrderId(),
			GetterUtil.getLong(commerceDeliveryTermId), 0,
			_language.getLanguageId(actionRequest.getLocale()));
	}

	private void _updateName(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");
		String name = ParamUtil.getString(actionRequest, "name");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_commerceOrderService.updateCommerceOrder(
			commerceOrder.getExternalReferenceCode(), commerceOrderId,
			commerceOrder.getBillingAddressId(),
			commerceOrder.getCommerceShippingMethodId(),
			commerceOrder.getShippingAddressId(),
			commerceOrder.getAdvanceStatus(),
			commerceOrder.getCommercePaymentMethodKey(), name,
			commerceOrder.getPurchaseOrderNumber(),
			commerceOrder.getShippingAmount(),
			commerceOrder.getShippingOptionName(), commerceOrder.getSubtotal(),
			commerceOrder.getTotal());
	}

	private void _updateOrderSummary(ActionRequest actionRequest)
		throws Exception {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_commerceOrderService.updateCommerceOrderPrices(
			commerceOrder.getCommerceOrderId(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"shippingAmount"),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"shippingDiscountAmount"),
			commerceOrder.getShippingDiscountPercentageLevel1(),
			commerceOrder.getShippingDiscountPercentageLevel2(),
			commerceOrder.getShippingDiscountPercentageLevel3(),
			commerceOrder.getShippingDiscountPercentageLevel4(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"subtotal"),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"subtotalDiscountAmount"),
			commerceOrder.getSubtotalDiscountPercentageLevel1(),
			commerceOrder.getSubtotalDiscountPercentageLevel2(),
			commerceOrder.getSubtotalDiscountPercentageLevel3(),
			commerceOrder.getSubtotalDiscountPercentageLevel4(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"taxAmount"),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(), "total"),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"totalDiscountAmount"),
			commerceOrder.getTotalDiscountPercentageLevel1(),
			commerceOrder.getTotalDiscountPercentageLevel2(),
			commerceOrder.getTotalDiscountPercentageLevel3(),
			commerceOrder.getTotalDiscountPercentageLevel4());
	}

	private void _updatePaymentMethod(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		_checkPermission(
			_commerceOrderService.getCommerceOrder(commerceOrderId),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);

		String paymentMethodKey = ParamUtil.getString(
			actionRequest, "paymentMethodKey");

		_commerceOrderLocalService.updateCommercePaymentMethodKey(
			commerceOrderId, paymentMethodKey);
	}

	private void _updatePaymentStatus(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_checkPermission(
			commerceOrder,
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);

		int paymentStatus = ParamUtil.getInteger(
			actionRequest, "paymentStatus");

		_commercePaymentEngine.updateOrderPaymentStatus(
			commerceOrderId, paymentStatus, commerceOrder.getTransactionId(),
			StringPool.BLANK);
	}

	private void _updatePaymentTerms(
			ActionRequest actionRequest, ActionResponse actionResponse)
		throws IOException, PortalException {

		String commercePaymentTermId = ParamUtil.getString(
			actionRequest, "commercePaymentTermId");

		if (!Validator.isNumber(commercePaymentTermId)) {
			SessionErrors.add(actionRequest, "paymentTermsInvalid");

			String redirect = ParamUtil.getString(actionRequest, "redirect");

			sendRedirect(actionRequest, actionResponse, redirect);
		}

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_commerceOrderService.updateTermsAndConditions(
			commerceOrder.getCommerceOrderId(), 0,
			GetterUtil.getLong(commercePaymentTermId),
			_language.getLanguageId(actionRequest.getLocale()));
	}

	private void _updatePrintedNote(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");
		String printedNote = ParamUtil.getString(actionRequest, "printedNote");

		_commerceOrderService.updatePrintedNote(commerceOrderId, printedNote);
	}

	private void _updatePurchaseOrderNumber(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");
		String purchaseOrderNumber = ParamUtil.getString(
			actionRequest, "purchaseOrderNumber");

		_commerceOrderService.updatePurchaseOrderNumber(
			commerceOrderId, purchaseOrderNumber);
	}

	private void _updateRequestedDeliveryDate(ActionRequest actionRequest)
		throws Exception {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		Date requestedDeliveryDate = DateUtil.parseDate(
			"yyyy-MM-dd",
			ParamUtil.getString(actionRequest, "requestedDeliveryDate"),
			actionRequest.getLocale());

		Calendar calendar = CalendarFactoryUtil.getCalendar(
			requestedDeliveryDate.getTime());

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			CommerceOrder.class.getName(), actionRequest);

		_commerceOrderService.updateInfo(
			commerceOrder.getCommerceOrderId(), commerceOrder.getPrintedNote(),
			calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH),
			calendar.get(Calendar.YEAR), calendar.get(Calendar.HOUR_OF_DAY),
			calendar.get(Calendar.MINUTE), serviceContext);
	}

	private void _updateShippingAddress(ActionRequest actionRequest)
		throws PortalException {

		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		_commerceOrderService.updateShippingAddress(
			commerceOrderId, ParamUtil.getLong(actionRequest, "countryId"),
			ParamUtil.getLong(actionRequest, "regionId"),
			ParamUtil.getString(actionRequest, "city"),
			ParamUtil.getString(actionRequest, "description"),
			ParamUtil.getString(actionRequest, "name"),
			ParamUtil.getString(actionRequest, "phoneNumber"),
			ParamUtil.getString(actionRequest, "street1"),
			ParamUtil.getString(actionRequest, "street2"),
			ParamUtil.getString(actionRequest, "street3"),
			ParamUtil.getString(actionRequest, "subtype"),
			ParamUtil.getString(actionRequest, "zip"),
			ServiceContextFactory.getInstance(
				CommerceOrder.class.getName(), actionRequest));
	}

	private void _updateTotals(ActionRequest actionRequest) throws Exception {
		long commerceOrderId = ParamUtil.getLong(
			actionRequest, "commerceOrderId");

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			commerceOrderId);

		_checkPermission(
			commerceOrder,
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES);

		CommerceContext commerceContext =
			(CommerceContext)actionRequest.getAttribute(
				CommerceWebKeys.COMMERCE_CONTEXT);

		_commerceOrderEngine.updateCommerceOrder(
			commerceOrder.getExternalReferenceCode(),
			commerceOrder.getCommerceOrderId(),
			commerceOrder.getBillingAddressId(),
			commerceOrder.getCommerceShippingMethodId(),
			commerceOrder.getShippingAddressId(),
			commerceOrder.getAdvanceStatus(),
			commerceOrder.getCommercePaymentMethodKey(),
			commerceOrder.getName(), commerceOrder.getPurchaseOrderNumber(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"shippingPrice"),
			commerceOrder.getShippingOptionName(),
			commerceOrder.getShippingWithTaxAmount(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(),
				"subtotal"),
			commerceOrder.getSubtotalWithTaxAmount(),
			commerceOrder.getTaxAmount(),
			_commercePriceFormatter.parse(
				actionRequest, false, CommerceOrder.class.getName(), "total"),
			commerceOrder.getTotalDiscountAmount(),
			commerceOrder.getTotalWithTaxAmount(), commerceContext, false);
	}

	@Reference
	private CommerceAddressService _commerceAddressService;

	@Reference
	private CommerceInventoryAuditTypeRegistry
		_commerceInventoryAuditTypeRegistry;

	@Reference
	private CommerceInventoryBookedQuantityLocalService
		_commerceInventoryBookedQuantityLocalService;

	@Reference
	private CommerceOrderEngine _commerceOrderEngine;

	@Reference
	private CommerceOrderHttpHelper _commerceOrderHttpHelper;

	@Reference
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.commerce.model.CommerceOrder)"
	)
	private ModelResourcePermission<CommerceOrder>
		_commerceOrderModelResourcePermission;

	@Reference(
		target = "(resource.name=" + CommerceOrderConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _commerceOrderPortletResourcePermission;

	@Reference
	private CommerceOrderService _commerceOrderService;

	@Reference
	private CommercePaymentEngine _commercePaymentEngine;

	@Reference
	private CommercePriceFormatter _commercePriceFormatter;

	@Reference
	private CommerceShipmentService _commerceShipmentService;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

}