package com.walmart.controller;

import com.walmart.model.User;
import com.walmart.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
@RequestMapping("/api")
public class AppController {

    @Autowired
    private UserService userService;


    // Think: Mono<User> means A User will arrive later


    // Mono = 0 or 1 item, Mono<User> Represents a single asynchronous result. Mono.empty();
    // Possible outcomes: 1 User or No User, but never multiple users.

    // Flux = 0 to N items, Represents a stream of multiple items. Flux.empty();

    // Mono → Flux: Mono<User> mono = getUser();
    // Flux<User> flux = mono.flux();

    //Flux → Mono:
    //Flux<User> flux = getUsers();
    //Mono<User> first = flux.next();

    @GetMapping("/user-mvc")
    public User getUserMvc() {
        return new User("Anuj-mvc", 1L);
    }

    @GetMapping("/user-webflux")
    public Mono<User> getUserWebFlux() {
        return Mono.just(
                new User("Anuj-webflux", 2L)
        );
    }

    /**
     * Request returns after 5 seconds.
     * But no thread is blocked for 5 seconds.
     */
    @GetMapping("/user-slow")
    public Mono<User> slow() {
        return Mono.just( new User("Anuj-webflux", 3L)).delayElement(Duration.ofSeconds(5));
    }

    @GetMapping("/user-list")
    public Flux<User> getUserFlux() {
        return Flux.just(
                new User( "Anuj",1L),
                new User( "Rahul",2L),
                new User("Amit",3L)
        );
    }

    @GetMapping("/user-fluxToMono")
    public Mono<User> fluxToMono() {
        Flux<User> flux = Flux.just(
                new User( "Anuj",10L),
                new User( "Rahul",20L),
                new User("Amit",30L)
        );
        Mono<User> userMono = flux.next();
        return userMono;
    }

    @GetMapping("/user-monoToFlux")
    public Flux<User> monoToFlux() {
        Mono<User> userMono = Mono.just(new User("Anuj",100l));
        Flux<User> flux = userMono.flux();
        return flux;
    }

    @GetMapping("/todo")
    public Mono<String> todo() {
        return userService.getTodo();
    }
}
