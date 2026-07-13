5. Threading Model

This is a favorite interview topic.

Questions:

What is Netty?
What is an Event Loop?
How many threads does WebFlux create?
What is Event Loop Starvation?


6. Backpressure
7. 7. Hot vs Cold Publishers

Streaming Responses

Context Propagation

Equivalent of ThreadLocal in reactive systems.

Traditional:

ThreadLocal<String>

Reactive:

Context

Very important for:

Correlation IDs
Tracing
Authentication


## Reactive Programming
```
10000 requests
      ↓
Each request waits 500ms for another service

MVC: Lots of blocked threads
WebFlux:Few threads, Lots of outstanding requests
```

**Note:** In WebFlux, a small number of event-loop threads can manage a large number of outstanding I/O operations because threads are not blocked while waiting for network or database responses. The work is resumed only when the I/O operation completes.


**Q. For heavy computation, Reactive programming doesn't help. Why?**
```
public Report generateReport() {}
or
public byte[] processLargeImage() {}

```
A. Reactive Programming helps with waiting. It does not help with computing.

**Q. But let say when we receive the response back for the network for let say 10k request, does it then choke the system? or increase the response time?**
<br> It depends on what happens after the response arrives.

- Case 1: Very Little Processing (Ideal): Even if thousands of responses arrive around the same time, the event-loop threads can process them quickly.
- Case 2: Heavy CPU Work After Response: Now you've got a problem.
- This is called `Event Loop Starvation` Netty's event-loop threads are precious.

If you do:
```
.map(response -> expensiveCalculation(response))
```
on the event loop, you can destroy performance.



**Q. Why shouldn't you perform blocking or CPU-heavy operations on Netty event-loop threads?**
- Because event-loop threads are responsible for processing many concurrent requests. 
- Blocking or CPU-intensive work can starve the event loop and increase latency for all requests. 
- WebFlux does not eliminate bottlenecks. It only eliminates the bottleneck caused by threads waiting for I/O.

**Note:** Spring Boot start a reactive web server (typically Netty) instead of the traditional Tomcat-based MVC stack


## WebFlux Threading Model
A small number of event-loop threads serve many requests.

### Traditional Spring MVC

Suppose a request arrives. 
Flow:
```
Tomcat Thread-1
↓
Controller
↓
Service
↓
Repository
↓
Response
```

Same thread throughout.
- Request-1 -> Thread-1
- Request-2 -> Thread-2
- Request-3 -> Thread-3

### WebFlux + Netty
- Typically, Event Loop Threads ≈ CPU Cores
- So on an 8-core machine: 8-16 threads may handle thousands of concurrent requests.
```
Request sent
     ↓
Register callback
     ↓
Release thread
```
EventLoop-1 becomes free. It can now process:

```
Request-2
Request-3
Request-4
...
```

Suppose after 500ms, User Service Response Arrives

```
OS notifies Netty:

Socket Ready

EventLoop-2 picks it up.
```

```
Response
↓
Continue Pipeline
↓
Return Response
```
Notice:
- Request started on EventLoop-1
- Finished on EventLoop-2

**Imp:** Why `ThreadLocal` Becomes Dangerous? Because In WebFlux, Thread can change.

### Event Loop Starvation
```
@GetMapping("/users")
public Mono<User> getUser() {
    return webClient.get()
    .retrieve()
    .bodyToMono(User.class)
    .map(user -> {
        Thread.sleep(5000); -> Tis is bad because now that event loop can't process anything else.
        return user;
    });
}
```
Blocking Calls Are Also Dangerous
```
.map(user -> jdbcTemplate.query(...))
OR
.map(user -> Thread.sleep(...))
```
All of them block the event loop.

**Q. Interview Trick Question What prints?**
```
Mono.just("A")
    .map(v -> {
        System.out.println(Thread.currentThread());
        return v;
    });
```
A. Nothing, because Reactive streams are `lazy`. No `subscriber`. No `execution`.

**Q. So each event loop thread maintains its own queue and lifecycle. right? Thread-B cannot access Thread-A event loop?**
A. 
- Each EventLoop has exactly one thread responsible for executing its tasks.
- So if thread-1
- So EventLoop-1's queue is processed only by Thread-1.

## Event-Loop Architecture
How does a system distribute 8 event loop threads across an 8-core machine when balancing incoming connection requests, event loop processing, and execution workflow?

A common misconception is:
```
EventLoop-1 -> Accept requests
EventLoop-2 -> Read responses
EventLoop-3 -> Execute application code
```
That's not how it works.

On an 8-core machine, you might have something like:
- 1 Boss Thread
- 8 Worker EventLoop Threads

`Boss Thread`: Its only job is to Accept TCP connections.
When a new connection arrives:
```
Client connects
↓
Boss accepts connection
↓
Assigns connection to one Worker EventLoop
```

- Each EventLoop owns many connections. 
- Remember, event loop is per thread, not per connection. So single thread with 100 connection will only have one event loop queue. We will talk about `Head Of line Blocking` later.
```
EventLoop-1
├── Connection A
├── Connection B
├── Connection C
└── Connection D

EventLoop-2
├── Connection E
├── Connection F
└── Connection G
```
Potentially thousands of connections per event loop.



**Q. So each event loop thread maintains its own queue and lifecycle. right? thread-b cannot access thread-a event loop?**
<br>Yes, that's essentially correct.
<br> Think of each EventLoop as:
```
EventLoop-1
├── Thread-1
├── Task Queue
├── Scheduled Task Queue
└── Owned Connections

EventLoop-2
├── Thread-2
├── Task Queue
├── Scheduled Task Queue
└── Owned Connections
```
Each EventLoop has exactly one thread responsible for executing its tasks.


**Q. Let say one thread has 10 connection. then each connection will have its own event loop queue right?**
<br> A. Actually, no. This is a very common misunderstanding. 
- The queue belongs to the EventLoop, not to each connection.
- 10 connections share the same EventLoop and therefore share the same EventLoop thread.

**Q. If there is one event queue per thread, doesn't a long-running task block the queue? For example, if Connection 1 arrives first but takes a long time, and Connection 2 arrives right after but finishes quickly, won't Connection 2 be delayed waiting for Connection 1, increasing overall latency?**
<br> The answer is yes, to some extent, and that's one of the trade-offs of the event-loop model.
Since EventLoop-1 is single-threaded:
```
Process Conn1 Event (50ms)
↓
Process Conn2 Event (1ms)
```
- Conn2 must wait.
- So although Conn2's network response arrived earlier (or at the same time), it cannot be processed until Conn1's event finishes.
- This Is Called `Head-of-Line Blocking`

**Q. Doesn't This Make WebFlux Bad?**

Not really.
Because WebFlux assumes:
EventLoop work is tiny

```
Typical event-loop work:

deserializeJson()
mapToDto()
writeResponse()
```
Often microseconds to a few milliseconds.
<br> So the queue moves very fast.

Answer: Yes, events assigned to the same EventLoop are processed sequentially by that EventLoop's dedicated thread. Therefore, a long-running task can delay subsequent events and increase latency for other connections handled by the same EventLoop. This is a form of head-of-line blocking. To avoid this, event-loop work should remain lightweight, and CPU-intensive or blocking operations should be offloaded to worker schedulers such as Schedulers.parallel() or Schedulers.boundedElastic()



## Backpressure
What happens?
```
Producer
↓
10000 msgs/sec

Consumer
↓
100 msgs/sec
```
Messages start accumulating.
```
Memory grows
Queue grows
Eventually OOM
```

Think Kafka.
```
Producer
↓
Kafka
↓
Consumer
```
Kafka absorbs the pressure by storing data.
<br> But memory is not infinite.

#### Restaurant Analogy
Without backpressure:
```
Waiter keeps bringing food
even though your table is full.
```
Eventually:
```
Food falls off table.
```

With backpressure:
```
Customer:
Bring me 2 dishes.

Waiter:
Okay.

Customer finishes.

Customer:
Bring next 2.
```
Much safer.

#### Java Iterator Analogy
Think about this:
```
List<Integer> list =
List.of(1,2,3,4,5);

Iterator<Integer> itr =
list.iterator();
```
Now who controls the speed?
```
while(itr.hasNext()) {
Integer value = itr.next();
}
```
The consumer.
<br> The list is not pushing values.
<br> The consumer is pulling.


### Why Is This Needed?

```
Flux<Order> orders = orderStream();
Suppose: 100,000 orders/sec
```
Your service writes them to DB.

```
orders.subscribe(
    order -> repository.save(order)
);
```

```
Database can do: 100 writes/sec
Producer: 100000/sec
Consumer: 100/sec
```

Huge mismatch. 
<br> Without backpressure:

- Memory fills
- Queue fill
- GC pressure
- OOM

**Note:** Backpressure only works if the upstream source supports it.
```
Backpressure is not: Producer becoming slower
Backpressure is: Producer is forbidden from sending more than the consumer has requested.
```

**Q. So the producer keep on producing, just that consumer controls how much it want to consume. In kafka term, the broker can run OOM. Correct?**
```
Usually no.

Kafka is intentionally built to absorb backlog.

More likely:

Disk fills up
Retention limits reached
Old messages deleted

before JVM OOM occurs.
```


## Error Handling
Traditional:
```
try {
    call();
} catch(Exception e) {
    fallback();
}
```
Reactive:
```
serviceCall()
.onErrorResume(ex -> fallback());
```

#### Reactive World
```
Mono<User>
Flux<User>
```
represent future work.
<br> The exception may happen:

<br> 1 second later
<br> 10 seconds later
<br> On another thread
<br> After network response arrives

So this won't work:
```
try {
    Mono<User> mono = service.getUser();
} catch(Exception ex) {
    // won't catch async errors
}
```
**Because**: No execution has happened yet.
<br> **Remember**: Reactive streams are lazy.

### Reactive Signals

A stream can produce only three signals:
```
onNext(value)

onError(exception) // the stream terminates.

onComplete()
```

#### Most Common Production Pattern
```
return webClient.get()
.retrieve()
.bodyToMono(User.class)
.timeout(Duration.ofSeconds(2))
.retryWhen(
    Retry.backoff(
    3,
    Duration.ofMillis(500)
    )
)
.onErrorResume(
    ex -> fallbackUser()
);
```
Meaning:
```
Call API
↓
Timeout after 2 sec
↓
Retry 3 times
↓
Still failing?
↓
Fallback
```

## Hot vs Cold Publishers
### Cold Publisher: 
A Cold Publisher starts producing data separately for each subscriber.

Think:
```
Netflix Movie
```
When you press Play:
```
Movie starts from beginning
```
When another person presses Play:
```
Movie starts again from beginning
```
Everyone gets their own copy.

```declarative
Mono<String> mono = Mono.fromSupplier(() -> {
        System.out.println("API Called");
        return "User";
    });

```
```
mono.subscribe(System.out::println);
mono.subscribe(System.out::println);
```

Final output:
```
API Called
User

API Called
User
```
The source executed twice.

**Q. Why is it called "Cold"?**
<br> Because until someone subscribes:Nothing happens
<br> The publisher is idle. `Cold`

```declarative
Mono<User> userMono =
    webClient.get()
             .uri("/user/1")
             .retrieve()
             .bodyToMono(User.class);
```
Only when:userMono.subscribe(); does the HTTP call occur.

### Hot Publisher
Hot Publishers generate data independently of subscribers.
<br> Think:
```
Live Cricket Match
```
Match starts at 2 PM.
<br> You join:
```
2:05 PM
```
You miss first 5 minutes.

Another person joins:
```
2:20 PM
```
They miss first 20 minutes.
<br> The source keeps running regardless of subscribers.

```declarative
Flux<Long> flux =
    Flux.interval(Duration.ofSeconds(1));
```
If subscriber joins later:
<br> Current value only
<br> Not the past values.


```declarative
Flux<Long> hotFlux =
    Flux.interval(Duration.ofSeconds(1))
        .share();
```

#### Easy Memory Trick
```
Cold = Netflix
Starts for every viewer

Hot  = Live TV
Already running
```



## Context Propagation
**Q. Why is ThreadLocal unreliable in WebFlux?**
<br> Reactive execution can switch threads multiple times, so values stored in ThreadLocal may not be available throughout the reactive pipeline.

**Q. If my request stays on one EventLoop thread, why can't I use ThreadLocal?"**
<br> Scenario 1: Pure Netty Pipeline

If your code never leaves the EventLoop thread:
```declarative

@GetMapping("/hello")
public Mono<String> hello() {
    return Mono.just("hello")
        .map(String::toUpperCase);
}
```
then execution may indeed remain on the same EventLoop thread.
```
EventLoop-1
↓
map()
↓
response
```
In this very simple case, ThreadLocal might appear to work.


**The Important Distinction**

People often hear:
```
One connection = One EventLoop
```
and conclude:
```
One request = One thread
```
That is not guaranteed.

A more accurate statement is:
```
A request starts on an EventLoop thread.
```
But Reactor operators can move execution elsewhere.


### Question
Design a reactive service calling three downstream APIs in parallel and explain map vs flatMap, zip, merge, R2DBC, and error handling strategies.

```declarative
Mono<User> userMono =
    userClient.getUser(id);

Mono<List<Order>> ordersMono =
    orderClient.getOrders(id);

Mono<List<Product>> recMono =
    recommendationClient.getRecommendations(id);
```

```declarative
Mono<UserSummary> summary =
    Mono.zip(
        userMono,
        ordersMono,
        recMono
    )
    .map(tuple ->
        new UserSummary(
            tuple.getT1(),
            tuple.getT2(),
            tuple.getT3()
        )
    );
```
zip() waits for all publishers.



