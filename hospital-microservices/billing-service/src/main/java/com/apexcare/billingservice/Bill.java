package com.apexcare.billingservice;
import jakarta.persistence.*; import java.math.*; import java.time.*;
@Entity @Table(name="bills")
public class Bill {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Integer id; private Integer patientId,appointmentId; private BigDecimal amount; private String status,paymentMethod; private LocalDateTime createdAt;
 @PrePersist public void init(){if(createdAt==null)createdAt=LocalDateTime.now();}
 public Bill(){} public Integer getId(){return id;} public void setId(Integer v){id=v;} public Integer getPatientId(){return patientId;} public void setPatientId(Integer v){patientId=v;} public Integer getAppointmentId(){return appointmentId;} public void setAppointmentId(Integer v){appointmentId=v;} public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;} public String getPaymentMethod(){return paymentMethod;} public void setPaymentMethod(String v){paymentMethod=v;} public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}