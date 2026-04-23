package com.example.orderservice.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.orderservice.service.OrderApplicationService;

// we will have a controller for the order service.
// the job of this controller is to handle the incoming requests
// this class returns the data in form of json, and not servers HTML.
/* 
@RestController
public class HelloController {
    @GetMapping("/hello")
    public String hello() {
        return "Hello, World!";
    }
}
// visitng the url with "hello" will return "Hello, World!"
*/

@RestController
// RequestMapping is used to map the incoming requests to the controller
@RequestMapping("/orders")
public class OrderController {
    private final OrderApplicationService orderService;

    // constructor
    public OrderController(OrderApplicationService orderService) {
        this.orderService = orderService;
    }

    // now , we need to have a method to handle incoming requests.
    // since, this is a order controller, we have to create orders
    @PostMapping
    // the response is in the form of json, through REST
    @ResponseStatus(HttpStatus.CREATED)
    // request body gets the data from client, which is in the form of json.
    // this request body is then converted to a java obj
    public OrderResponse placeOrder(@RequestBody PlaceOrderRequest request) {
        return orderService.placeOrder(request);
    }
    // get order by its id
    // path variable has the ability to look into the request url, and get the id from it.
    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }


     
}