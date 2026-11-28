package com.apexcare.billingservice;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface BillRepository extends JpaRepository<Bill,Integer>{List<Bill> findByPatientId(Integer id);}