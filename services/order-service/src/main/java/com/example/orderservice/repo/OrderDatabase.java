package com.example.orderservice.repo;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Query;
import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.ProcessStatus;

public interface OrderDatabase extends JpaRepository<Order, Long> {

    List<Order> findTop100ByProcessStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
         ProcessStatus processStatus, Instant createdAt);

   
    //@Query("SELECT o FROM Order o WHERE o.processStatus = :processStatus AND o.createdAt < :createdAt ORDER BY o.createdAt ASC")
    //List<Order> findTop100ByProcessStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
      //      org.springframework.data.repository.query.Param("processStatus") ProcessStatus processStatus, 
        //    org.springframework.data.repository.query.Param("createdAt") Instant createdAt);
}

