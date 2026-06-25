package com.pharmacy.supplier.service;

import com.pharmacy.supplier.dto.request.CreatePurchaseOrderRequest;
import com.pharmacy.supplier.dto.request.ReceivePurchaseOrderRequest;
import com.pharmacy.supplier.dto.response.PurchaseOrderResponse;
import com.pharmacy.supplier.model.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderService {

    PurchaseOrderResponse createPurchaseOrder(CreatePurchaseOrderRequest request);

    PurchaseOrderResponse getPurchaseOrderById(Long id);

    PurchaseOrderResponse getPurchaseOrderByOrderNumber(String orderNumber);

    Page<PurchaseOrderResponse> getAllPurchaseOrders(Pageable pageable);

    Page<PurchaseOrderResponse> getPurchaseOrdersBySupplier(Long supplierId, Pageable pageable);

    Page<PurchaseOrderResponse> getPurchaseOrdersByStatus(PurchaseOrder.OrderStatus status, Pageable pageable);

    PurchaseOrderResponse approvePurchaseOrder(Long id);

    PurchaseOrderResponse receivePurchaseOrder(Long id, ReceivePurchaseOrderRequest request);

    PurchaseOrderResponse cancelPurchaseOrder(Long id, String reason);
}
