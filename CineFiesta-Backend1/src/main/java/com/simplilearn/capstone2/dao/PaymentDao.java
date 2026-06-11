package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Payment;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentDao extends CrudRepository<Payment, Integer> {

	List<Payment> findByOrder(OrderDetail order);
}
