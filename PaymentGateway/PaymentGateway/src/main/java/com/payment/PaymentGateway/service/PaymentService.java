package com.payment.PaymentGateway.service;


import com.payment.PaymentGateway.entity.PaymentOrder;
import com.payment.PaymentGateway.repo.PaymentRepo;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    private String keyId;

    private String keySecret;

    @Autowired
    private PaymentRepo paymentRepo;
    @Autowired
    private EmailService emailService;

    public String createOrder(PaymentOrder orderDetails) throws RazorpayException {
        System.out.println("Inside Service");
        RazorpayClient client=new RazorpayClient(keyId,keySecret);

        JSONObject orderRequest=new JSONObject();
        orderRequest.put("amount",
                (int) (orderDetails.getAmount().doubleValue() * 100));
        orderRequest.put("currency","INR");
        orderRequest.put("receipt","txn_"+ UUID.randomUUID());

        Order razapayOrder=client.orders.create(orderRequest);

        System.out.println(razapayOrder.toString());
        orderDetails.setOrderId(razapayOrder.get("id"));
        orderDetails.setStatus("CREATED");
        orderDetails.setCreatedAt(LocalDateTime.now());

        paymentRepo.save(orderDetails);
        return razapayOrder.toString();
    }
    public void updateOrderStatus(String paymentId,String orderId,String status)
    {
        PaymentOrder order;
        order = paymentRepo.findByOrderId(orderId);
        order.setPaymentId(paymentId);
        order.setStatus(status);
        paymentRepo.save(order);
        if("SUCCESS".equalsIgnoreCase(order.getStatus()));
        {
            emailService.sendEmail(order.getEmail(),order.getName()
            ,order.getCourseName(),order.getAmount());
        }
    }


}
